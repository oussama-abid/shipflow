# 1. Transactional outbox for domain events

Date: 2026-11-30
Status: Accepted

## Context

When a shipment's status changes, shipment-service saves the change in PostgreSQL and publishes a `ShipmentStatusChanged` event to RabbitMQ. These are two systems that cannot share a transaction. Publishing directly from the service caused two failure modes:

- If the service crashed after the commit but before publishing, the event was lost and other services stayed out of date without anyone noticing.
- If RabbitMQ was unavailable, the status change failed even though the database was healthy.

## Decision

Events are written to an `outbox` table in th[events.md](../events.md)e same database transaction as the status change. A scheduled relay in shipment-service reads unpublished rows in creation order, publishes them to RabbitMQ, waits for the broker's publisher confirm, and only then marks them as published.
[events.md](../events.md)
Rows are selected with `FOR UPDATE SKIP LOCKED`, so several instances of the service can run the relay without publishing the same row twice at the same time.

## Consequences

- A status change cannot be saved without its event, and no event exists for a change that was rolled back.
- Status changes keep working while RabbitMQ is down. Events are delayed, not lost.
- Delivery is at-least-once. If the relay crashes after publishing but before marking a row, the event is published again. Consumers must detect duplicates by `eventId`.
- Events reach RabbitMQ up to about one second after the change instead of immediately.
- The outbox table grows over time. Published rows can be deleted by a cleanup job later.

## Alternatives considered

- **Publish directly after the commit:** simple, but events are lost if the service stops between commit and publish.
- **Distributed transaction (XA) across PostgreSQL and RabbitMQ:** RabbitMQ does not support it well, and it adds complexity and latency.
- **Change data capture (e.g. Debezium) reading the database log:** reliable, but needs extra infrastructure that this project does not otherwise require.
