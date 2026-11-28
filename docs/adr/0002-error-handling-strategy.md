# ADR 0002 — Error handling strategy

- Status: Accepted
- Date: 2026-11-28

## Context

An ingestion reads hundreds of thousands of observations from a remote API and writes them to PostgreSQL, in two processing modes that must stay comparable. Failures of different natures can happen: invalid data, transient network or server errors, permanent client errors, and unexpected technical errors.

Spring Batch offers fault tolerance (skip and retry), but only in chunk mode, and its retry does not apply to the reader.

## Decision

Each kind of failure gets its own, explicit treatment:

| Failure | Treatment |
|---------|-----------|
| Invalid data (missing value, impossible period, non-numeric value) | Filtered by the domain rules, with a reason; counted in `filter_count`. No exception is raised. |
| Transient source failure (timeout, connection error, 5xx, 429) | Retried with an exponential back-off by a decorator of `ObservationSource`. |
| Permanent source failure (other 4xx, unreadable response) | Not retried: the job fails immediately. |
| Persistent outage, unexpected error | The job fails; its root cause is recorded and exposed by the API. A failed ingestion can be restarted and resumes after the last committed observation. |

Spring Batch skip is not used.

## Consequences

- Both modes handle failures identically, which keeps their comparison fair.
- No error is silently ignored: a job either completes with every valid observation stored, or fails visibly with its cause.
- Retries happen around each call to the source, which protects the reader in both modes.
- An unexpected error in a single item fails the whole job instead of being skipped; it must be fixed, then the ingestion restarted. This is accepted, as such errors reveal bugs rather than bad data.
