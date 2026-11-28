# DBnomics Batch

[![CI](https://github.com/Med-Amine-Omr/dbnomics-batch/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/Med-Amine-Omr/dbnomics-batch/actions/workflows/ci.yml)

Spring Batch application that ingests a dataset from [DBnomics](https://db.nomics.world), applies transformations and loads the result into PostgreSQL, using two processing approaches:

- **Sequential**: items are read, transformed and written one by one (one transaction per item).
- **Chunk**: items are read and transformed one by one, then written in batches (one transaction per chunk).

The goal is to compare both approaches on the same dataset and the same business rules.

## Tech stack

- Java 21
- Spring Boot 4.2 / Spring Batch 6
- PostgreSQL 17, Flyway
- Docker Compose, Testcontainers
- GitHub Actions

## Getting started

### Prerequisites

- JDK 21
- Docker

### Run with Docker

Only Docker is required:

```bash
docker compose up --build
```

PostgreSQL starts first; the application starts once the database is healthy.
The API is then available on `http://localhost:8080` (Swagger UI: `http://localhost:8080/swagger-ui.html`).

To restrict the ingestion, uncomment the `command` line of the `app` service in `docker-compose.yml`,
for example `["--ingestion.dimension-filters.geo=FR"]`.

### Run from the sources

Requires JDK 21 and Docker:

```bash
cp .env.example .env
docker compose up -d postgres
./mvnw spring-boot:run
```

### Run the tests

```bash
./mvnw verify
```

Integration tests start a disposable PostgreSQL 17 container with Testcontainers: Docker must be running.

## Dataset

[Eurostat — Unemployment by sex and age, monthly data](https://db.nomics.world/Eurostat/une_rt_m) (`une_rt_m`), fetched from the [DBnomics API](https://api.db.nomics.world/v22) — about 2,000 series, from 1994 onwards.

Each series is identified by its dimensions: frequency, seasonal adjustment, age class, unit (percentage of the labour force or thousand persons), sex and geopolitical entity (countries and aggregates such as the European Union or the euro area).

The client is configured in `application.yml`:

| Property | Default | Description |
|----------|---------|-------------|
| `dbnomics.base-url` | `https://api.db.nomics.world/v22` | API root URL |
| `dbnomics.connect-timeout` | `5s` | Connection timeout |
| `dbnomics.read-timeout` | `30s` | Response timeout |

To check the adapter against the real API:

```bash
./mvnw test -Ddbnomics.live=true -Dtest=DbnomicsObservationSourceLiveTest
```

The schema is managed by Flyway (`src/main/resources/db/migration`).

Observations are stored in the `observation` table, one row per series and period.
The unique constraint `uk_observation_series_period` carries the domain identity of an observation: every write is an upsert (`INSERT ... ON CONFLICT DO UPDATE`), so running an ingestion twice never creates duplicates.

| Method | Used by | Database calls |
|--------|---------|----------------|
| `save(observation)` | sequential mode | one statement per observation |
| `saveAll(observations)` | chunk mode | one JDBC batch per chunk |

The repository opens no transaction: transaction boundaries belong to the batch step, which is what differs between the two processing modes.

What to ingest is configured with the `ingestion.*` properties:

| Property | Default | Description |
|----------|---------|-------------|
| `ingestion.provider-code` | `Eurostat` | Provider of the dataset |
| `ingestion.dataset-code` | `une_rt_m` | Dataset to ingest |
| `ingestion.dimension-filters` | none (whole dataset) | Accepted values per dimension, e.g. `geo: [FR, DE]` |
| `ingestion.page-size` | `50` | Series read per call to the source (max 1000) |

## Running the ingestion

### Sequential mode

One observation per transaction: the tasklet reads, transforms and stores a single observation, then Spring Batch commits and calls it again.

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.batch.job.enabled=true --spring.batch.job.name=sequentialIngestionJob --ingestion.dimension-filters.geo=FR"
```

Execution metrics are stored by Spring Batch in `batch_step_execution` (`read_count`, `write_count`, `filter_count`, `commit_count`, start and end times).

### Sequential mode

One observation per transaction: the tasklet reads, transforms and stores a single observation,
then Spring Batch commits and calls it again.

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.batch.job.enabled=true --spring.batch.job.name=sequentialIngestionJob --ingestion.dimension-filters.geo=FR run=1"
```

### Chunk mode

Observations are read and transformed one by one, then written `chunkSize` at a time
in a single JDBC batch, one transaction per chunk.

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--spring.batch.job.enabled=true --spring.batch.job.name=chunkIngestionJob --ingestion.dimension-filters.geo=FR chunkSize=100,java.lang.Long run=1"
```

### Job parameters

Arguments of the form `name=value[,type]` are job parameters. A completed job instance cannot run again with the same parameters: change `run` (`run=2`, `run=3`, ...) to start a new execution.

Both modes share the same reader, the same business rules and the same repository: only the transaction boundaries differ. A test checks that they store exactly the same data.

## Architecture

The application follows a hexagonal architecture with a domain model based on Domain-Driven Design.
See [ADR 0001](docs/adr/0001-hexagonal-architecture-and-ddd.md) for the rationale.

```
com.amineomrani.dbnomics
├── domain            business model and rules, plain Java
│   ├── model         value objects, Observation aggregate
│   ├── service       ObservationTransformer
│   └── exception
├── application       ports (and use cases)
│   └── port.out      ObservationSource, ObservationRepository
└── infrastructure    adapters: DBnomics, PostgreSQL, Spring Batch, REST
```

Dependencies always point inwards. This is enforced by [ArchUnit tests](src/test/java/com/amineomrani/dbnomics/ArchitectureTest.java).

### Business rules

| Rule | Description |
|------|-------------|
| R1 | An observation without a value is rejected |
| R2 | The period code must match the series frequency and denote a real period |
| R3 | Values are stored as fixed-scale decimals (4 decimal places) |
| R4 | Values in thousands of persons are normalized to persons |
| R5 | The observation flag is turned into a quality status |
| R6 | The reporting area is classified as a country or an aggregate and mapped to its ISO code |

Both processing modes, sequential and chunk, apply exactly the same rules through the same domain service.

## REST API

Interactive documentation: `http://localhost:8080/swagger-ui.html`.

| Method | Path | Description |
|--------|------|-------------|
| `POST` | `/api/ingestions` | Start an ingestion in the background: `{"mode": "SEQUENTIAL"}` or `{"mode": "CHUNK", "chunkSize": 100}`. Answers `202 Accepted` with a `Location` header |
| `GET` | `/api/ingestions/{id}` | Status and metrics of an execution: read, written, filtered, commits, duration, failure causes |
| `GET` | `/api/ingestions/comparison` | Latest completed sequential and chunk executions side by side, with `speedUp` and `commitReduction` |
| `POST` | `/api/ingestions/{id}/restart` | Restart a failed ingestion: the new execution resumes after the last committed observation |

Only one ingestion runs at a time (`409 Conflict` otherwise): both modes write to the same table, and running them concurrently would distort their durations. Errors follow RFC 9457 (`application/problem+json`).

```bash
curl -X POST localhost:8080/api/ingestions -H 'Content-Type: application/json' -d '{"mode":"SEQUENTIAL"}'
curl -X POST localhost:8080/api/ingestions -H 'Content-Type: application/json' -d '{"mode":"CHUNK","chunkSize":100}'
curl localhost:8080/api/ingestions/comparison
```

## Error handling

See [ADR 0002](docs/adr/0002-error-handling-strategy.md).

- Invalid observations are filtered by the business rules and counted, never silently dropped.
- Transient source failures are retried with an exponential back-off (3 retries: 1 s, 2 s, 4 s by default):

| Property | Default |
|----------|---------|
| `dbnomics.retry.max-retries` | `3` |
| `dbnomics.retry.delay` | `1s` |
| `dbnomics.retry.multiplier` | `2.0` |
| `dbnomics.retry.max-delay` | `10s` |

- A job that still fails exposes its root cause through `GET /api/ingestions/{id}` and can be restarted: the reader position is saved at every commit, so no observation is processed twice.

## Sequential vs Chunk

Both modes share the same reader, business rules and writer; only the transaction boundaries differ.

| | Sequential | Chunk |
|---|---|---|
| Transaction | one per observation | one per chunk (`chunkSize`, configurable) |
| Commits | about N | about N / chunkSize |
| Database round trips | one statement per observation | one JDBC batch per chunk |
| Restart granularity | last committed observation | last committed chunk |

Run both modes, then compare them with `GET /api/ingestions/comparison`: it reports the durations, the commit counts, the speed-up and whether both runs processed the same input (`sameInput`).
