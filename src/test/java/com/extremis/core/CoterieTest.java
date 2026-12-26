package com.extremis.core;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * L'enum Coterie convertit les libelles libres stockes en base
 * (casse, accents et pluriel compris) vers les coteries du wiki
 * (page "Effet jdr des coteries").
 */
class CoterieTest {

    @Test
    void reconnaitLesLibellesDuWikiEtDuSeeder() {
        assertThat(Coterie.depuisLibelle("Achéron")).isEqualTo(Coterie.ACHERON);
        assertThat(Coterie.depuisLibelle("Achéronais")).isEqualTo(Coterie.ACHERON);
        assertThat(Coterie.depuisLibelle("Saabi")).isEqualTo(Coterie.SAABIS);
        assertThat(Coterie.depuisLibelle("jacobin")).isEqualTo(Coterie.JACOBINS);
        assertThat(Coterie.depuisLibelle("Cathare")).isEqualTo(Coterie.CATHARES);
        assertThat(Coterie.depuisLibelle("templiers")).isEqualTo(Coterie.TEMPLIERS);
        assertThat(Coterie.depuisLibelle("Conquistadors")).isEqualTo(Coterie.CONQUISTADORS);
        assertThat(Coterie.depuisLibelle("Fériques")).isEqualTo(Coterie.FEERIQUES);
        assertThat(Coterie.depuisLibelle("Lotus blanc")).isEqualTo(Coterie.LOTUS_BLANC);
        assertThat(Coterie.depuisLibelle("esthete")).isEqualTo(Coterie.ESTHETES);
        assertThat(Coterie.depuisLibelle("Culte du plaisir")).isEqualTo(Coterie.CULTE_DU_PLAISIR);
        assertThat(Coterie.depuisLibelle("Zaporogues")).isEqualTo(Coterie.ZAPOROGUES);
    }

    @Test
    void renvoieNullPourAucuneCoterieOuLibelleInconnu() {
        assertThat(Coterie.depuisLibelle("aucune")).isNull();
        assertThat(Coterie.depuisLibelle("")).isNull();
        assertThat(Coterie.depuisLibelle("   ")).isNull();
        assertThat(Coterie.depuisLibelle(null)).isNull();
        assertThat(Coterie.depuisLibelle("Truands")).isNull();
    }

    @Test
    void libelleAfficheLaCoterieAvecSesAccents() {
        assertThat(Coterie.ACHERON.libelle()).isEqualTo("Achéron");
        assertThat(Coterie.FEERIQUES.libelle()).isEqualTo("Féériques");
        assertThat(Coterie.CULTE_DU_PLAISIR.libelle()).isEqualTo("Culte du plaisir");
    }
}
