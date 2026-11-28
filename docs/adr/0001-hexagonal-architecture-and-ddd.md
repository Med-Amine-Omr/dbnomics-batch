# ADR 0001 — Hexagonal architecture and Domain-Driven Design

- Status: Accepted
- Date: 2026-11-27

## Context

The application ingests a dataset from DBnomics, transforms it and stores it in PostgreSQL.
The same ingestion must run in two modes — sequential and chunk — so that both can be compared.

For the comparison to be meaningful, both modes must execute exactly the same business rules and differ only in how the processing is orchestrated.

The data source (DBnomics REST API), the storage (PostgreSQL) and the orchestration (Spring Batch) are technical concerns that may change independently of the business rules.

## Decision

We use a hexagonal architecture (ports and adapters) with a domain model based on Domain-Driven Design tactical patterns.

- `domain`: business model and rules, in plain Java. No dependency on Spring or any framework.
  - Value objects (`Period`, `SeriesKey`, `CountryCode`, `ObservationValue`) are immutable records that validate themselves.
  - `Observation` is the aggregate root, identified by its series key and period.
  - `ObservationTransformer` is a domain service that turns a raw observation into an `Observation`.
- `application`: use cases and ports.
  - Inbound ports describe what the application offers.
  - Outbound ports describe what the application needs (`ObservationSource`, `ObservationRepository`), expressed in the domain language.
- `infrastructure`: adapters and technical configuration.
  - Inbound adapters: REST API.
  - Outbound adapters: DBnomics client, PostgreSQL persistence.
  - Spring Batch adapter: orchestrates the ingestion in sequential and chunk modes, reusing the same domain service and ports.

Dependencies always point inwards. This rule is enforced by ArchUnit tests.

`Observation` is its own aggregate root rather than part of a `TimeSeries` aggregate:
batch processing handles items one at a time, and loading a whole series would defeat streaming.
Its natural identity (series key + period) also makes ingestion idempotent.

## Consequences

- Both processing modes share the same domain logic and ports: the measured difference comes only from the orchestration.
- Business rules are unit-tested without Spring, Docker or network access.
- The data source or the storage can be replaced by writing a new adapter.
- More types and mapping code than a layered architecture. This cost is accepted given the comparison requirement and the expected evolution of the code.
