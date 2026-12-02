# ShipFlow

[![CI](https://github.com/oussama-abid/shipflow/actions/workflows/ci.yml/badge.svg)](https://github.com/oussama-abid/shipflow/actions/workflows/ci.yml)

Event-driven logistics backend built with Spring Boot, PostgreSQL and RabbitMQ. Shipments move through a strict status lifecycle, and every status change is published as an event that other services consume.

The project is planned in four sprints with GitHub issues. The shipment service, reliable event publishing and the tracking service are done; idempotent consumers, a notification service and a live dashboard come next.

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
    exchange --> queue[[tracking queue]]
    subgraph tracking-service
        queue --> listener[Listener] --> timeline[(tracking-db<br/>timeline)]
        trackingApi[REST API] --> timeline
    end
    client -->|REST| trackingApi
    exchange -.->|planned| notification[notification-service]
```

A status change and its `ShipmentStatusChanged` event are saved in the same database transaction. A relay then publishes unpublished events to RabbitMQ and marks them only after the broker confirms them. A saved change can therefore never lose its event, and RabbitMQ being down does not block the API. See [ADR 0001](docs/adr/0001-transactional-outbox.md).

The tracking service has its own queue and its own database. It stores every status change as a timeline entry, so it can answer tracking requests without calling the shipment service.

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
- **REST API:** create, look up, list with paging, sorting and a status filter, and change status; Bean Validation, consistent JSON error
