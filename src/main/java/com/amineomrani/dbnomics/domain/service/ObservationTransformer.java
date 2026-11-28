package com.amineomrani.dbnomics.domain.service;

import com.amineomrani.dbnomics.domain.exception.InvalidObservationValueException;
import com.amineomrani.dbnomics.domain.exception.InvalidPeriodException;
import com.amineomrani.dbnomics.domain.model.Observation;
import com.amineomrani.dbnomics.domain.model.ObservationId;
import com.amineomrani.dbnomics.domain.model.ObservationStatus;
import com.amineomrani.dbnomics.domain.model.ObservationValue;
import com.amineomrani.dbnomics.domain.model.Period;
import com.amineomrani.dbnomics.domain.model.RawObservation;
import com.amineomrani.dbnomics.domain.model.RejectionReason;
import com.amineomrani.dbnomics.domain.model.ReportingArea;
import com.amineomrani.dbnomics.domain.model.TransformationResult;
import com.amineomrani.dbnomics.domain.model.TransformationResult.Accepted;
import com.amineomrani.dbnomics.domain.model.TransformationResult.Rejected;
import com.amineomrani.dbnomics.domain.model.UnitOfMeasure;

import java.util.Objects;

/**
 * Applies the business rules that turn a raw observation into an {@link Observation}.
 *
 * <ol>
 *     <li>R1 — an observation without a value is rejected.</li>
 *     <li>R2 — the period code must match the series frequency and denote a real period.</li>
 *     <li>R3 — the value must be a number; it is kept as a fixed-scale decimal.</li>
 *     <li>R4 — values in thousands of persons are normalized to persons.</li>
 *     <li>R5 — the observation flag is turned into a quality status.</li>
 *     <li>R6 — the reporting area is classified (country or aggregate) and mapped to its ISO code.</li>
 * </ol>
 *
 * <p>Stateless and therefore thread-safe: one instance can be shared by all processing threads.
 */
public class ObservationTransformer {

    /**
     * Applies the business rules to a raw observation.
     *
     * @return the accepted observation, or the reason why it was rejected; never {@code null}
     */
    public TransformationResult transform(RawObservation raw) {
        Objects.requireNonNull(raw, "raw observation must not be null");

        if (!raw.hasAmount()) {
            return new Rejected(raw, RejectionReason.MISSING_VALUE,
                    "No value published for " + raw.seriesKey() + "@" + raw.periodCode());
        }

        Period period;
        try {
            period = new Period(raw.periodCode(), raw.frequency());
        } catch (InvalidPeriodException e) {
            return new Rejected(raw, RejectionReason.INVALID_PERIOD, e.getMessage());
        }

        ObservationValue value;
        try {
            UnitOfMeasure unit = new UnitOfMeasure(raw.unitCode(), raw.unitLabel());
            value = ObservationValue.parse(raw.rawAmount(), unit).normalized();
        } catch (InvalidObservationValueException e) {
            return new Rejected(raw, RejectionReason.INVALID_VALUE, e.getMessage());
        }

        Observation observation = new Observation(
                new ObservationId(raw.seriesKey(), period),
                raw.seriesName(),
                value,
                ObservationStatus.fromFlag(raw.flag()),
                ReportingArea.of(raw.areaCode(), raw.areaLabel()),
                raw.dimensions());
        return new Accepted(observation);
    }
}
