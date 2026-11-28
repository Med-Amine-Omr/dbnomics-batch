package com.amineomrani.dbnomics.domain.model;

/**
 * Why a raw observation was not turned into an {@link Observation}.
 */
public enum RejectionReason {

    /** The provider reported no value for the period. */
    MISSING_VALUE,

    /** The published value is not a number. */
    INVALID_VALUE,

    /** The period code does not match the series frequency or is not a real period. */
    INVALID_PERIOD
}
