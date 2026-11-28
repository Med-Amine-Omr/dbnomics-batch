# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.1.0]

### Added

- Spring Boot 4.2 project with Spring Batch 6 and a JDBC job repository.
- PostgreSQL 17 service with Docker Compose.
- Configuration externalized through environment variables.
- Integration test running on PostgreSQL 17 with Testcontainers.
- GitHub Actions CI pipeline (build and tests).
- Project documentation: README, contributing guide, changelog.

## [0.2.0]

### Added

- Hexagonal architecture with a DDD domain model, documented in ADR 0001.
- Domain value objects: `Frequency`, `Period`, `SeriesKey`, `UnitOfMeasure`, `ObservationValue`, `ObservationStatus`, `ReportingArea`.
- `Observation` aggregate root, identified by its series and period.
- `ObservationTransformer` domain service applying the business rules R1 to R6.
- Outbound ports `ObservationSource` and `ObservationRepository`.
- Architecture rules enforced by ArchUnit tests.

### Changed

- CI badge shows the status of the `main` branch.

## [0.3.0]

### Added

- DBnomics adapter implementing `ObservationSource` with `RestClient`: paged requests, dimension filters, connect and read timeouts.
- Anti-corruption layer translating DBnomics series (parallel arrays, `NA` marker, observation flags, frequency names) into domain raw observations.
- `ObservationSourceException` reporting unreachable or failing sources.
- Domain services declared as Spring beans from the composition root.
- Opt-in live test against the real DBnomics API.

## [0.4.0] - 2026-11-28

### Added

- `observation` table created by the Flyway migration `V1`, with a unique constraint on series and period, check constraints mirroring domain invariants, and dimensions stored as JSONB.
- PostgreSQL adapter implementing `ObservationRepository` with plain JDBC: idempotent upserts, single-statement `save` and batched `saveAll`.
- Integration tests of the repository on PostgreSQL 17 with Testcontainers.

## [0.5.0] - 2026-11-28

### Added

- Ingestion settings (`ingestion.*`): provider, dataset, dimension filters and page size.
- Restartable paged reader of raw observations, keeping one page in memory and saving its position at every commit.
- Sequential ingestion job: a tasklet step reading, transforming and storing one observation per transaction.

### Changed

- The page size moved from the DBnomics client settings (`dbnomics.page-size`) to the ingestion settings (`ingestion.page-size`): paging is driven by the batch reader, which must not depend on the DBnomics adapter.

## [0.6.0] - 2026-11-28

### Added

- Chunk ingestion job: raw observations are read and transformed one by one, then written in batches through `ObservationRepository.saveAll`, one transaction per chunk.
- Chunk size set per execution with the `chunkSize` job parameter, defaulting to `ingestion.chunk-size`.
- Test proving that the sequential and chunk jobs store exactly the same data.

### Fixed

- Job parameters were silently ignored: Spring Batch 6 drops the parameters of a job that defines an incrementer. Both jobs now run without incrementer; each execution is made unique by its parameters.

## [0.7.0] - 2026-11-28

### Added

- Ingestion use cases: start an ingestion, follow an execution, compare the latest sequential and chunk executions (speed-up, commit reduction, same-input check).
- REST API: `POST /api/ingestions` (202 Accepted, asynchronous launch), `GET /api/ingestions/{id}`, `GET /api/ingestions/comparison`.
- Only one ingestion runs at a time (409 Conflict otherwise), so that measured durations stay comparable.
- Errors returned as RFC 9457 problem details.
- OpenAPI documentation and Swagger UI (`/swagger-ui.html`).
- Root cause of failed steps recorded in the step execution context and exposed by the API.

## [0.8.0] - 2026-11-28

### Added

- Transient DBnomics failures (timeouts, connection errors, 5xx, 429) are retried with an exponential back-off (`dbnomics.retry.*`); permanent failures (other 4xx, unreadable responses) are not.
- `POST /api/ingestions/{id}/restart`: a failed ingestion resumes after its last committed observation.
- One start line and one summary line (read, written, filtered, commits, duration) logged for every ingestion.
- ADR 0002 documenting the error handling strategy.

## [0.9.0] - 2026-11-28

### Added

- Multi-stage Dockerfile: the application is built with the JDK, then runs on a JRE image as a non-root user, with the jar split into Spring Boot layers for efficient caching, and a health check on the Actuator.
- Application service in Docker Compose, started once PostgreSQL is healthy: `docker compose up --build` runs the whole stack.
- CI job building the Docker image once the tests pass.

## [1.0.0] - 2026-11-29

### Added

- The application listens on the `PORT` provided by the hosting platform (8080 by default).

### Changed

- README finalized for delivery.
