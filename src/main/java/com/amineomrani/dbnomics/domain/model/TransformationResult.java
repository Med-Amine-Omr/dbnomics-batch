package com.amineomrani.dbnomics.domain.model;

import java.util.Objects;

/**
 * Outcome of applying the business rules to a raw observation: either an accepted
 * {@link Observation}, or a rejection with its reason.
 *
 * <p>The interface is sealed: these are the only two possible outcomes, so a
 * {@code switch} over a result is checked for exhaustiveness by the compiler.
 */
public sealed interface TransformationResult {

    /** The raw observation passed all business rules. */
    record Accepted(Observation observation) implements TransformationResult {

        public Accepted {
            Objects.requireNonNull(observation, "observation must not be null");
        }
    }

    /** The raw observation broke a business rule and must not be stored. */
    record Rejected(RawObservation source, RejectionReason reason, String detail) implements TransformationResult {

        public Rejected {
            Objects.requireNonNull(source, "source must not be null");
            Objects.requireNonNull(reason, "reason must not be null");
            detail = detail == null ? reason.name() : detail;
        }
    }
}
