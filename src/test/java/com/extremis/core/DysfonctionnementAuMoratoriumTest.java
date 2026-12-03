package com.extremis.core;

import com.extremis.catalog.Missions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de la mission "Dysfonctionnement au moratorium" (wiki, page du
 * meme nom) : l'interrogation du personnel est un test de ragot aide,
 * chaque reussite intermediaire facilite le test final d'intelligence,
 * et l'echec de tous les tests conduit a l'echec de la mission.
 */
class DysfonctionnementAuMoratoriumTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void chaqueReussiteFaciliteLeTestFinalEtMeneALaVictoire() {
        Character agent = agent();
        // sans maitrise particuliere : ragot (80), intuition (80) puis
        // revelation de la source (80 + 10 + 10 = 100) reussissent
        Mission mission = Missions.dysfonctionnementAuMoratoriumRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(agent), script(1, 1, 1), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("La difficult\u00e9 du test de l'\u00e9v\u00e9nement "
                        + "revelation-de-la-source sera baiss\u00e9e de 10."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("(cible 100 sur D100)"));
        // le jet du test final apparait dans les logs du journal
        assertThat(execution.logLines())
                .anyMatch(l -> l.aUnJet() && l.texte().contains("(cible 100 sur D100)"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("vampirisait les autres pensionnaires"));
    }

    @Test
    void unNecromancienCommuniqueAvecLesSemisVivants() {
        Character agent = agent().withMaitrise("N\u00e9cromancie");
        // le ragot echoue, la communication avec les semi vivants
        // (volonte, cible 50 + 30 + 20 = 100) reussit et apporte +30,
        // l'intuition echoue : le bilan envoie quand meme au test final
        Mission mission = Missions.dysfonctionnementAuMoratoriumRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(agent), script(100, 1, 100, 1), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("communiquer avec les semi vivants"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Au moins une piste a \u00e9t\u00e9 trouv\u00e9e"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("(cible 110 sur D100)"));
        assertThat(execution.logLines())
                .anyMatch(l -> l.aUnJet() && l.texte().contains("(cible 110 sur D100)"));
    }

    @Test
    void unSpecialisteDeLElectroniqueInspecteLeMateriel() {
        Character agent = agent().withMaitrise("\u00c9lectronique");
        // le ragot echoue, l'inspection du materiel (intelligence, cible
        // 80) reussit et apporte +20, l'intuition echoue : victoire au
        // test final (80 + 20 = 100)
        Mission mission = Missions.dysfonctionnementAuMoratoriumRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(agent), script(100, 1, 100, 1), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("inspecter le mat\u00e9riel"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("d\u2019origine surnaturelle"));
    }

    @Test
    void lechecDeTousLesTestsFaitEchouerLaMission() {
        Character agent = agent();
        // tous les tests echouent : aucune piste, l'enquete est au
        // point mort
        Mission mission = Missions.dysfonctionnementAuMoratoriumRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(agent), script(100, 100), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isFinished()).isTrue();
        assertThat(execution.isReussie()).isFalse();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Aucune piste"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("les d\u00e9c\u00e8s pr\u00e9matur\u00e9s continuent "
                        + "au moratorium"));
    }

    private Character agent() {
        return new Character("a", "Alice")
                .withSkill(Competence.RAGOT, 50)
                .withSkill(Competence.VOLONTE, 50)
                .withSkill(Competence.INTELLIGENCE, 50)
                .withSkill(Competence.INTUITION, 50);
    }

    private static RandomSource script(int... jets) {
        return new RandomSource() {
            private int i = 0;

            @Override
            public int roll() {
                return jets[Math.min(i++, jets.length - 1)];
            }
        };
    }

    private static List<String> textesDuJournal(MissionExecution execution) {
        return execution.logLines().stream().map(LigneJournal::texte).toList();
    }
}
