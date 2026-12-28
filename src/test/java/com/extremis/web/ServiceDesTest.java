package com.extremis.web;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class ServiceDesTest {

    private final ServiceDes service = new ServiceDes();

    @Test
    void leDeEstRenduEnSvgDataUri() {
        String uri = service.dataUri(7);
        assertThat(uri).startsWith("data:image/svg+xml;base64,");
        String svg = svg(uri);
        assertThat(svg).contains("<svg").contains("<polygon").contains("<text");
    }

    @Test
    void chaqueFacePorteSonChiffre() {
        // le de des unites affiche son chiffre, de "0" a "9"
        assertThat(chiffre(service.dataUri(1))).isEqualTo("1");
        assertThat(chiffre(service.dataUri(9))).isEqualTo("9");
        assertThat(chiffre(service.dataUri(0))).isEqualTo("0");
        assertThat(chiffre(service.dataUri(12))).isEqualTo("2");
    }

    @Test
    void leDeDesDizainesAfficheSesDizaines() {
        // le de des dizaines affiche "00" a "90"
        assertThat(chiffre(service.dataUriDizaines(0))).isEqualTo("00");
        assertThat(chiffre(service.dataUriDizaines(7))).isEqualTo("70");
        assertThat(chiffre(service.dataUriDizaines(9))).isEqualTo("90");
        assertThat(chiffre(service.dataUriDizaines(12))).isEqualTo("20");
    }

    private String svg(String uri) {
        return new String(Base64.getDecoder().decode(uri.substring("data:image/svg+xml;base64,".length())),
                StandardCharsets.UTF_8);
    }

    private String chiffre(String uri) {
        String svg = svg(uri);
        int debut = svg.indexOf('>', svg.indexOf("<text")) + 1;
        int fin = svg.indexOf("</text>", debut);
        return svg.substring(debut, fin);
    }
}
