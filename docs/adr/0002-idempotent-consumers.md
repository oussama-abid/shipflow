# ADR 0002: Idempotent consumers with processed event IDs

## Status

Accepted

## Context

The transactional outbox and RabbitMQ deliver events at least once. If the outbox relay crashes after RabbitMQ received an event but before the event is marked as published, the relay sends it again. Consumers can therefore receive the same event more than once.

Processing an event twice must not change the result twice. In the tracking-service a duplicate must not change the timeline. In the planned notification-service a duplicate would send the same email twice, which cannot be undone.

## Decision

Every consumer service has its own `processed_events` table in its own database, with the event ID as the primary key and the time of processing.

When an event arrives, the consumer:

1. Checks whether the event ID is already in `processed_events`. If it is, the event is skipped and the message is acknowledged.
2. Otherwise performs its effect and inserts the event ID into `processed_events` in the same database transaction.

Because both writes share one transaction, either both are saved or neither is. If the same event arrives twice at the same moment, the primary key rejects the second insert and its transaction is rolled back.

## Consequences

- Redelivered events never change the result.
- The same pattern works for every consumer, whether its effect is a database row or a message such as an email.
- Each consumer needs one extra table and one extra lookup per event.
- The table grows with every event. Old rows can be deleted later, once redelivery of such old events is no longer possible.

## Alternatives considered

- **Use the timeline entry itself as proof of processing.** The timeline already uses the event ID as its primary key, so for the tracking-service alone this would be enough. It was rejected because it does not work for consumers whose effect is not a row per event, such as sending emails, and it mixes business data with message handling.
- **One shared table for all services.** Rejected because each service owns its own data, and one service having processed an event says nothing about another.
- **Exactly-once delivery from the broker.** Not available with RabbitMQ in this setup, and it would not cover redelivery caused by the outbox relay.
