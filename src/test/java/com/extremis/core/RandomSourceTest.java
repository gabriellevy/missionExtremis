package com.extremis.core;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RandomSourceTest {
    @Test
    void laConversionDuD100RespecteLesBornesDuDeDemande() {
        RandomSource source = new RandomSource() {
            private final int[] jets = {1, 10, 11, 100};
            private int index;

            @Override
            public int roll() {
                return jets[index++];
            }
        };

        assertThat(source.de(10)).isEqualTo(1);
        assertThat(source.de(10)).isEqualTo(10);
        assertThat(source.de(10)).isEqualTo(1);
        assertThat(source.de(10)).isEqualTo(10);
    }
}
