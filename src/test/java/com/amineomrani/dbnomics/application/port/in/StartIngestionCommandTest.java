package com.amineomrani.dbnomics.application.port.in;

import com.amineomrani.dbnomics.application.model.ProcessingMode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StartIngestionCommandTest {

    @Test
    void accepts_a_sequential_or_chunk_command() {
        assertThatNoException().isThrownBy(() -> new StartIngestionCommand(ProcessingMode.SEQUENTIAL, null));
        assertThatNoException().isThrownBy(() -> new StartIngestionCommand(ProcessingMode.CHUNK, null));
        assertThatNoException().isThrownBy(() -> new StartIngestionCommand(ProcessingMode.CHUNK, 500));
    }

    @Test
    void requires_a_mode() {
        assertThatThrownBy(() -> new StartIngestionCommand(null, null))
                .isInstanceOf(InvalidIngestionCommandException.class)
                .hasMessage("mode is required");
    }

    @Test
    void rejects_a_chunk_size_in_sequential_mode() {
        assertThatThrownBy(() -> new StartIngestionCommand(ProcessingMode.SEQUENTIAL, 100))
                .isInstanceOf(InvalidIngestionCommandException.class)
                .hasMessageContaining("CHUNK");
    }

    @Test
    void rejects_a_chunk_size_below_one() {
        assertThatThrownBy(() -> new StartIngestionCommand(ProcessingMode.CHUNK, 0))
                .isInstanceOf(InvalidIngestionCommandException.class);
    }
}
