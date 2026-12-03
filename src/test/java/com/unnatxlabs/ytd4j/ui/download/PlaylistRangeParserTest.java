package com.unnatxlabs.ytd4j.ui.download;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PlaylistRangeParserTest {

    @Test
    void parsesSingleNumbersAndRangesWithinBounds() {
        Set<Integer> indices = PlaylistPickerDialog.parseRangeSpec("1-3, 5, 8-12", 10);

        assertThat(indices).containsExactlyInAnyOrder(1, 2, 3, 5, 8, 9, 10);
    }

    @Test
    void ignoresInvalidTokensSafely() {
        Set<Integer> indices = PlaylistPickerDialog.parseRangeSpec("abc, 2-4, , 99", 5);

        assertThat(indices).containsExactlyInAnyOrder(2, 3, 4);
    }
}
