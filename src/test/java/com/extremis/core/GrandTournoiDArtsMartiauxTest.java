package com.extremis.core;

import com.extremis.catalog.Missions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de la mission "Grand tournoi d'arts martiaux" (wiki, page du
 * meme nom) et de la boite d'evenements generiques "Combat a mains
 * nues un contre un" qu'elle reference pour chaque phase du tournoi.
 */
class GrandTournoiDArtsMartiauxTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");
    private static final RandomSource TOUJOURS_1 = () -> 1;

    @Test
    void laMissionNaccepteQuunSeulArrangeur() {
        assertThat(Missions.grandTournoiDArtsMartiaux().tailleEquipeMax()).isEqualTo(1);
        assertThat(Missions.grandTournoiDArtsMartiaux().evenementsParId()).containsKeys(
                "qualifications-bagarre", "quarts-de-finale-bagarre", "demi-finales-bagarre",
                "finale-bagarre", "attente-quarts-de-finale", "attente-demi-finales",
                "attente-finale", "elimine-du-tournoi", "champion-du-monde");
    }

    @Test
    void leChampionRemporteLesQuatreCombats() {
        Character agent = agent();
        // chaque combat : reussite majeure a la bagarre puis force reussie
        Mission mission = Missions.grandTournoiDArtsMartiauxRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(agent), TOUJOURS_1, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("ne parvient pas à se relever."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("L’arrangeur est champion du monde !"));
        // les quatre instances de la boite "Combat à mains nues un contre un" ont joue
        assertThat(textesDuJournal(execution).stream()
                .filter(l -> l.contains("ne parvient pas à se relever.")).count()).isEqualTo(4);
    }

    @Test
    void uneReussiteSimpleFaitBouclerLeCombat() {
        Character agent = agent();
        // qualifications : reussite simple (boucle), puis reussite majeure et force reussie,
        // le reste du tournoi se joue en reussites majeures
        Mission mission = Missions.grandTournoiDArtsMartiauxRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(agent),
                script(30, 1, 1, 1, 1, 1, 1, 1, 1, 1), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        // la bagarre des qualifications a ete tentee deux fois avant la qualification
        assertThat(textesDuJournal(execution).stream()
                .filter(l -> l.contains("tente le test de Bagarre")).count())
                .isGreaterThanOrEqualTo(2);
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("L’arrangeur inflige les dégâts standards"));
    }

    @Test
    void unEchecMajeurSuiviDunEchecDeForceElimineLarrangeur() {
        Character agent = agent();
        // qualifications : echec majeur a la bagarre (2D10 de degats), echec a la force de se relever
        Mission mission = Missions.grandTournoiDArtsMartiauxRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(agent),
                script(95, 2, 2, 100), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isFalse();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("encaisse un coup terrible"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("subit 2D10 degats"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("L’arrangeur ne parvient pas à se relever. Il est vaincu."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("L’arrangeur est éliminé du tournoi."));
        assertThat(agent.vitalite()).isEqualTo(6);
    }

    private Character agent() {
        return new Character("a", "Alice")
                .withSkill(Competence.BAGARRE, 50)
                .withSkill(Competence.FORCE, 50)
                .withSkill(Competence.ENDURANCE, 50);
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
