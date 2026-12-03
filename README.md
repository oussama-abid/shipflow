# ShipFlow

[![CI](https://github.com/oussama-abid/shipflow/actions/workflows/ci.yml/badge.svg)](https://github.com/oussama-abid/shipflow/actions/workflows/ci.yml)

Event-driven logistics backend built with Spring Boot, PostgreSQL and RabbitMQ. Shipments move through a strict status lifecycle, and every status change is published as an event that other services consume.

The project is planned in four sprints with GitHub issues. The shipment service, reliable event publishing, the tracking service, the notification service with idempotent event handling and a live event stream are done; an API gateway and a live dashboard come next.

## Architecture

```mermaid
flowchart LR
    client[Client] -->|REST| api
    subgraph shipment-service
        api[REST API] --> service[ShipmentService]
        service --> domain[Shipment<br/>state machine]
        service -->|one transaction| db[(shipment-db<br/>shipments + outbox)]
        relay[Outbox relay] -->|reads unpublished events| db
    end
    relay -->|publisher confirms| exchange{{RabbitMQ<br/>shipflow.events}}
    exchange --> tqueue[[tracking queue]]
    exchange --> nqueue[[notification queue]]
    subgraph tracking-service
        tqueue --> tlistener[Listener] --> timeline[(tracking-db<br/>timeline + processed events)]
        trackingApi[REST API] --> timeline
    end
    subgraph notification-service
        nqueue --> nlistener[Listener] --> notifications[(notification-db<br/>notifications + processed events)]
        notificationApi[REST API] --> notifications
    end
    client -->|REST| trackingApi
    client -->|REST| notificationApi
```

A status change and its `ShipmentStatusChanged` event are saved in the same database transaction. A relay then publishes unpublished events to RabbitMQ and marks them only after the broker confirms them. A saved change can therefore never lose its event, and RabbitMQ being down does not block the API. See [ADR 0001](docs/adr/0001-transactional-outbox.md).

Each event fans out to two independent consumers. Each has its own queue and its own database, so one service being down does not affect the other:

- The **tracking service** stores every status change as a timeline entry, so it can answer tracking requests without calling the shipment service.
- The **notification service** creates a customer notification for picked up, out for delivery and delivered. Notifications are stored instead of being sent as real emails.

Because events are delivered at least once, both consumers record every processed event ID in the same transaction as their effect and skip events they have already handled. See [ADR 0002](docs/adr/0002-idempotent-consumers.md).

## Shipment lifecycle

```mermaid
stateDiagram-v2
    [*] --> CREATED
    CREATED --> PICKED_UP
    CREATED --> CANCELLED
    PICKED_UP --> IN_TRANSIT
    IN_TRANSIT --> OUT_FOR_DELIVERY
    OUT_FOR_DELIVERY --> DELIVERED
    OUT_FOR_DELIVERY --> DELIVERY_FAILED
    DELIVERY_FAILED --> OUT_FOR_DELIVERY
    DELIVERY_FAILED --> RETURNED
    DELIVERED --> [*]
    RETURNED --> [*]
    CANCELLED --> [*]
```

Any other transition is rejected with `409 Conflict`.

## Features

- **Domain model:** the status lifecycle is a state machine in plain Java, covered by unit tests for every allowed and forbidden transition
- **REST API:** create, look up, list with paging, sorting and a status filter, and change status; Bean Validation, consistent JSON error responses (Problem Details) and Swagger UI
- **Persistence:** PostgreSQL with Flyway migrations; Hibernate only validates the schema
- **Optimistic locking:** clients send the version they last saw, so concurrent updates fail with `409` instead of overwriting each other
- **Events:** a versioned JSON contract published to the topic exchange `shipflow.events`, documented in [docs/events.md](docs/events.md)
- **Transactional outbox:** events are written in the same transaction as the change and published by a relay that uses publisher confirms and `FOR UPDATE SKIP LOCKED`, so it is safe to run on several instances
- **Fan-out:** one event reaches the tracking and notification services through separate queues; each service has its own database (database per service)
- **Tracking service:** stores a timeline per shipment
- **Live stream:** tracking-service pushes every new timeline entry to connected clients with Server-Sent Events, only after the database commit; heartbeats keep idle connections open, and `Last-Event-ID` lets a reconnecting client catch up
- **Notification service:** creates customer notifications for relevant statuses and ignores the others
- **Idempotent consumers:** every processed event ID is stored in the same transaction as its effect, so redelivered events are skipped
- **Correlation IDs:** every HTTP request gets an `X-Correlation-Id` that travels through the outbox and RabbitMQ to all consumers; all services write JSON logs that include it, so one request can be followed across the system
- **Tests:** unit tests, `@WebMvcTest` tests for the API and its error handling, and integration tests against real PostgreSQL and RabbitMQ with Testcontainers in every service, including duplicate delivery
- **Delivery:** multi-stage Dockerfiles with a non-root user, Docker Compose for the whole system, and GitHub Actions for all services on every pull request

## API

### shipment-service (port 8080)

| Method | Path | Result |
|---|---|---|
| `POST` | `/shipments` | `201 Created` with a `Location` header |
| `GET` | `/shipments/{trackingNumber}` | `200`, or `404` if unknown |
| `GET` | `/shipments?page=&size=&sort=&status=` | `200`, paged list |
| `POST` | `/shipments/{trackingNumber}/status` | `200`, or `409` for an invalid transition or a version conflict |

Example status change:

```http
POST /shipments/SF-7K2M9QX4/status
Content-Type: application/json

{ "status": "PICKED_UP", "expectedVersion": 0 }
```

### tracking-service (port 8081)

| Method | Path | Result |
|---|---|---|
| `GET` | `/tracking/{trackingNumber}` | `200` with the timeline, or `404` if no status change is known |
| `GET` | `/events/stream` | Server-Sent Events: every new timeline entry as a `timeline` event; send `Last-Event-ID` to receive entries missed while disconnected |

Example response:

```json
{
  "trackingNumber": "SF-7K2M9QX4",
  "timeline": [
    { "oldStatus": "CREATED", "newStatus": "PICKED_UP", "occurredAt": "2026-12-02T10:00:00Z" },
    { "oldStatus": "PICKED_UP", "newStatus": "IN_TRANSIT", "occurredAt": "2026-12-02T14:30:00Z" }
  ]
}
```

### notification-service (port 8082)

| Method | Path | Result |
|---|---|---|
| `GET` | `/notifications?trackingNumber=` | `200` with the notifications, or an empty list |

Example response:

```json
[
  {
    "trackingNumber": "SF-7K2M9QX4",
    "status": "PICKED_UP",
    "message": "Your shipment SF-7K2M9QX4 has been picked up.",
    "sentAt": "2026-12-02T10:00:01Z"
  }
]
```

The full documentation is available in Swagger UI while the services run.

## Run locally

Requirements: Docker.

```bash
cp .env.example .env
docker compose up --build
```

| What | URL |
|---|---|
| Shipment Swagger UI | http://localhost:8080/swagger-ui.html |
| Tracking Swagger UI | http://localhost:8081/swagger-ui.html |
| Notification Swagger UI | http://localhost:8082/swagger-ui.html |
| Health | http://localhost:8080/actuator/health (8081, 8082 for the other services) |
| RabbitMQ management | http://localhost:15672 (credentials from `.env`) |

## Tests

Requirements: Java 25 and a running Docker daemon for Testcontainers.

```bash
cd services/shipment-service && ./mvnw verify
cd ../tracking-service && ./mvnw verify
cd ../notification-service && ./mvnw verify
```

`verify` runs the unit and web tests with Surefire and the `*IT` integration tests with Failsafe. CI runs all services in parallel.

## Project structure

```
services/
├── shipment-service/src/main/java/dev/shipflow/shipment
│   ├── domain/        Shipment, status state machine, domain exceptions
│   ├── application/   ShipmentService: transactions and use cases
│   ├── persistence/   Spring Data repository
│   ├── api/           REST controller, request and response records, error handling
│   └── messaging/     event contract, outbox, relay, RabbitMQ configuration
├── tracking-service/src/main/java/dev/shipflow/tracking
│   ├── domain/        TimelineEntry
│   ├── application/   TimelineService: record events once, read the timeline
│   ├── persistence/   Spring Data repositories
│   ├── api/           REST controller, response records, error handling
│   └── messaging/     event record, processed events, queue and binding, listener
└── notification-service/src/main/java/dev/shipflow/notification
    ├── domain/        Notification, messages per status
    ├── application/   NotificationService: handle events once, read notifications
    ├── persistence/   Spring Data repositories
    ├── api/           REST controller, response record
    └── messaging/     event record, processed events, queue and binding, listener
```

The shipment domain package has no Spring or database dependencies, so the business rules are tested without starting the application.

## Documentation

- [Event contract](docs/events.md)
- [ADR 0001: Transactional outbox](docs/adr/0001-transactional-outbox.md)
- [ADR 0002: Idempotent consumers](docs/adr/0002-idempotent-consumers.md)

## Roadmap

**Sprint 1, domain and foundation** (done)
- [x] State machine, persistence with optimistic locking, REST API, Docker Compose, CI

**Sprint 2, events done right** (done)
- [x] RabbitMQ and the `ShipmentStatusChanged` event
- [x] Transactional outbox
- [x] tracking-service with a shipment timeline
- [x] Idempotent consumers
- [x] Correlation IDs across HTTP and RabbitMQ
- [x] notification-service
- [ ] Correlation IDs across HTTP and RabbitMQ

**Sprint 3, live board**
- [x] Live event stream with Server-Sent Events
- [ ] API gateway
- [ ] Angular dashboard

**Sprint 4, failure handling and delivery**
- [ ] Retries with a dead-letter queue, end-to-end tests, image publishing

## Tech stack

Java 25, Spring Boot 4, Spring Data JPA, PostgreSQL 18, Flyway, RabbitMQ 4, JUnit 5, AssertJ, Mockito, Awaitility, Testcontainers, springdoc-openapi, Docker, GitHub Actions
