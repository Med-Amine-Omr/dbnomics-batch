package com.amineomrani.dbnomics.domain.model;

import java.util.Arrays;

/**
 * Quality status of an observation, derived from the SDMX observation flag published with it.
 */
public enum ObservationStatus {

    /** No flag: the value is a regular, final value. */
    NORMAL(""),
    BREAK_IN_SERIES("b"),
    DEFINITION_DIFFERS("d"),
    ESTIMATED("e"),
    PROVISIONAL("p"),
    REVISED("r"),
    LOW_RELIABILITY("u"),
    /** A flag this application does not know yet. */
    OTHER(null);

    private final String flag;

    ObservationStatus(String flag) {
        this.flag = flag;
    }

    /**
     * Returns the status matching an observation flag.
     * A missing or blank flag means {@link #NORMAL}; an unknown flag means {@link #OTHER}.
     */
    public static ObservationStatus fromFlag(String flag) {
        String normalized = flag == null ? "" : flag.strip().toLowerCase();
        return Arrays.stream(values())
                .filter(status -> normalized.equals(status.flag))
                .findFirst()
                .orElse(OTHER);
    }
}
