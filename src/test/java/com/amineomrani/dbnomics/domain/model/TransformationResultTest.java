package com.amineomrani.dbnomics.domain.model;

import com.amineomrani.dbnomics.domain.model.TransformationResult.Accepted;
import com.amineomrani.dbnomics.domain.model.TransformationResult.Rejected;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TransformationResultTest {

    private static final RawObservation MISSING = new RawObservation(
            new SeriesKey("Eurostat", "une_rt_m", "M.NSA.TOTAL.PC_ACT.F.AT"), "name", Frequency.MONTHLY,
            "2024-03", null, null, "AT", "Austria", "PC_ACT", null, Map.of());

    @Test
    void can_be_handled_exhaustively_with_a_switch() {
        TransformationResult result = new Rejected(MISSING, RejectionReason.MISSING_VALUE, null);

        String outcome = switch (result) {
            case Accepted accepted -> "stored " + accepted.observation().id();
            case Rejected rejected -> "skipped: " + rejected.reason();
        };

        assertThat(outcome).isEqualTo("skipped: MISSING_VALUE");
    }

    @Test
    void uses_the_reason_as_detail_when_none_is_given() {
        assertThat(new Rejected(MISSING, RejectionReason.MISSING_VALUE, null).detail()).isEqualTo("MISSING_VALUE");
    }
}
