# ADR 0003: Frontend architecture for the live board

## Status

Accepted

## Context

The board is an Angular 22 app that shows shipments, their timelines and live events. It talks only to the API gateway. It has a few screens today (list, create form, detail, live feed) and will get login and roles in Sprint 5. The structure must stay easy to follow as features are added, and loading, empty and error states must be handled the same way on every screen.

## Decision

- **Feature folders.** Code is grouped by domain, not by file type: `shipments/`, `tracking/`, `events/`, `notifications/`. App-wide code lives in `core/` (HTTP interceptors, error handling, later authentication). Reusable UI pieces live in `shared/`.
- **Page and UI components.** Page components load data and hold state. UI components only display data through `input()` and report actions through `output()`.
- **API services per feature.** Each feature has one service that only talks HTTP to the gateway. The base URL comes from the environment files.
- **Signals for state.** State is kept in signals inside components and services. No state library.
- **`httpResource` for reading, `HttpClient` for actions.** Reading data uses `httpResource`, which provides value, loading and error as signals. Actions such as creating a shipment or changing a status use `HttpClient` directly.
- **Reactive Forms** for all forms, with the same validation rules as the backend. Server validation errors are shown at the matching field.
- **Angular Material** for UI components.
- **Lazy-loaded routes** per feature.

## Consequences

- Each feature can be read, changed and tested on its own.
- Loading, empty and error states follow the same pattern on every screen.
- No extra state library to learn or maintain.
- If shared state across many screens grows later, the signal services can be replaced by NgRx SignalStore without changing the UI components.
- Angular Material adds bundle size and gives the board a standard look.

## Alternatives considered

- **Folders by file type** (`components/`, `services/`). Rejected because related code gets spread across the project as it grows.
- **NgRx Store or NgRx SignalStore.** Rejected for now. The app has little shared state, and plain signals cover it with less code.
- **Signal Forms.** Rejected because Reactive Forms are stable and widely used.
- **Plain SCSS or Tailwind.** Rejected to save time on standard components such as tables, form fields and paginators.
