package com.amineomrani.dbnomics.application.port.out;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class SourcePageTest {

    @Test
    void points_to_the_next_page_while_series_remain() {
        SourcePage page = new SourcePage(List.of(), 0, 50, 120);

        assertThat(page.nextOffset()).isEqualTo(50);
        assertThat(page.isLast()).isFalse();
    }

    @Test
    void is_the_last_page_when_it_reaches_the_total() {
        assertThat(new SourcePage(List.of(), 100, 20, 120).isLast()).isTrue();
    }

    @Test
    void an_empty_page_is_the_last_one_even_if_the_total_says_otherwise() {
        assertThat(new SourcePage(List.of(), 100, 0, 120).isLast()).isTrue();
    }

    @Test
    void rejects_negative_counts() {
        assertThatIllegalArgumentException().isThrownBy(() -> new SourcePage(List.of(), -1, 0, 0));
    }
}
