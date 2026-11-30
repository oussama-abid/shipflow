# ShipFlow

[![CI](https://github.com/oussama-abid/shipflow/actions/workflows/ci.yml/badge.svg)](https://github.com/oussama-abid/shipflow/actions/workflows/ci.yml)

Event-driven logistics backend built with Spring Boot, PostgreSQL and RabbitMQ. Shipments move through a strict status lifecycle, and every status change is published as an event that other services can rely on.

The project is planned in four sprints with GitHub issues. The shipment service, its REST API and reliable event publishing are done; consumer services and a live dashboard come next.

## Architecture

```mermaid
flowchart LR
    client[Client] -->|REST| api
    subgraph shipment-service
        api[REST API] --> service[ShipmentService]
        service --> domain[Shipment<br/>state machine]
        service -->|one transaction| db[(PostgreSQL<br/>shipments + outbox)]
        relay[Outbox relay] -->|reads unpublished events| db
    end
    relay -->|publisher confirms| exchange{{RabbitMQ<br/>shipflow.events}}
    exchange -.->|planned| tracking[tracking-service]
    exchange -.->|planned| notification[notification-service]
```

A status change and its `ShipmentStatusChanged` event are saved in the same database transaction. A relay then publishes unpublished events to RabbitMQ and marks them only after the broker confirms them. A saved change can therefore never lose its event, and RabbitMQ being down does not block the API. See [ADR 0001](docs/adr/0001-transactional-outbox.md).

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
- **REST API:** create, look up, list with paging, sorting and a status filter, and change status; Bean Validation and errors as [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457); Swagger UI
- **Persistence:** PostgreSQL with Flyway migrations; Hibernate only validates the schema
- **Optimistic locking:** clients send the version they last saw, so concurrent updates fail with `409` instead of overwriting each other
- **Events:** a versioned JSON contract published to the topic exchange `shipflow.events`, documented in [docs/events.md](docs/events.md)
- **Transactional outbox:** events are written in the same transaction as the change and published by a relay that uses publisher confirms and `FOR UPDATE SKIP LOCKED`, so it is safe to run on several instances
- **Tests:** unit tests, `@WebMvcTest` tests for the API and its error handling, and integration tests against real PostgreSQL and RabbitMQ with Testcontainers
- **Delivery:** multi-stage Dockerfile with a non-root user, Docker Compose for the whole system, and GitHub Actions on every pull request

## API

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

The full documentation is available in Swagger UI while the service runs.

## Run locally

Requirements: Docker.

```bash
cp .env.example .env
docker compose up --build
```

| What | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Health | http://localhost:8080/actuator/health |
| RabbitMQ management | http://localhost:15672 (credentials from `.env`) |

## Tests

Requirements: Java 25 and a running Docker daemon for Testcontainers.

```bash
cd services/shipment-service
./mvnw verify
```

`verify` runs the unit and web tests with Surefire and the `*IT` integration tests with Failsafe.

## Project structure

```
services/shipment-service/src/main/java/dev/shipflow/shipment
├── domain/        Shipment, status state machine, domain exceptions
├── application/   ShipmentService: transactions and use cases
├── persistence/   Spring Data repository
├── api/           REST controller, request and response records, error handling
└── messaging/     event contract, outbox, relay, RabbitMQ configuration
```

The domain package has no Spring or database dependencies, so the business rules are tested without starting the application.

## Documentation

- [Event contract](docs/events.md)
- [ADR 0001: Transactional outbox](docs/adr/0001-transactional-outbox.md)

## Roadmap

**Sprint 1, domain and foundation** (done)
- [x] State machine, persistence with optimistic locking, REST API, Docker Compose, CI

**Sprint 2, events done right**
- [x] RabbitMQ and the `ShipmentStatusChanged` event
- [x] Transactional outbox
- [ ] tracking-service with a shipment timeline
- [ ] Idempotent consumers
- [ ] notification-service
- [ ] Correlation IDs across HTTP and RabbitMQ

**Sprint 3, live board**
- [ ] Server-Sent Events and an Angular dashboard

**Sprint 4, failure handling and delivery**
- [ ] Retries with a dead-letter queue, end-to-end tests, image publishing

## Tech stack

Java 25, Spring Boot 4, Spring Data JPA, PostgreSQL 18, Flyway, RabbitMQ 4, JUnit 5, AssertJ, Mockito, Testcontainers, springdoc-openapi, Docker, GitHub Actions
