# Events

ShipFlow services communicate through events published to RabbitMQ. This document is the contract between the producer and its consumers.

## Exchange

| Property | Value |
|---|---|
| Name | `shipflow.events` |
| Type | topic |
| Durable | yes |

Consumers declare their own queues and bind them to this exchange with a routing key pattern, for example `shipment.#` for all shipment events.

## ShipmentStatusChanged

| Property | Value |
|---|---|
| Producer | shipment-service |
| Routing key | `shipment.status.changed` |
| Content type | `application/json` |
| Current version | 1 |

Written to the outbox in the same transaction as the status change, and published to RabbitMQ by the outbox relay, usually within a second. A rejected change (invalid transition, version conflict, unknown shipment) does not produce an event.

### Fields

| Field | Type | Description |
|---|---|---|
| `eventId` | UUID | Unique ID of this event. Consumers use it to detect duplicates. |
| `eventVersion` | integer | Version of this event format. |
| `occurredAt` | ISO-8601 timestamp, UTC | When the status change happened. |
| `correlationId` | string, nullable | ID that links all events and logs of one request. Not yet set. |
| `trackingNumber` | string | Public identifier of the shipment, e.g. `SF-RRSI78RK`. |
| `oldStatus` | string | Status before the change. |
| `newStatus` | string | Status after the change. |

Possible status values: `CREATED`, `PICKED_UP`, `IN_TRANSIT`, `OUT_FOR_DELIVERY`, `DELIVERED`, `DELIVERY_FAILED`, `RETURNED`, `CANCELLED`.

### Example

```json
{
  "eventId": "5ffbe32f-d7ed-4e4a-a33c-edefd6d7ebd3",
  "eventVersion": 1,
  "occurredAt": "2026-11-30T13:11:03.852429730Z",
  "correlationId": null,
  "trackingNumber": "SF-RRSI78RK",
  "oldStatus": "PICKED_UP",
  "newStatus": "IN_TRANSIT"
}
```

## Rules for consumers

- Read the payload as JSON based on the fields above. Do not rely on the `__TypeId__` header, which contains a Java class name of the producer.
- Ignore fields you do not know. New optional fields can be added without a new version.
- Handle duplicates: the same `eventId` can be delivered more than once.
- The AMQP message_id property equals eventId.

## Versioning

- Adding an optional field keeps the version.
- Renaming or removing a field, or changing its type or meaning, is a breaking change and increases `eventVersion`.
- During a migration, the producer can publish both versions until all consumers have switched.
