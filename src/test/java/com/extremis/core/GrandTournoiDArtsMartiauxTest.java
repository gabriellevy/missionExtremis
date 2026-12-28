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
 * L'adversaire n'a pas une difficulte mais une base de competence
 * (BCEnnemi, wiki) pour toutes ses caracteristiques : la difficulte
 * des tests de l'arrangeur est le MODO de Brigandyne (50 - BCEnnemi),
 * et ses coups utilisent sa FOR de Brigandyne (BCEnnemi / 10). Les
 * degats suivent les regles de Brigandyne : frapper a mains nues
 * cause (FOR - 3) + RU du test de bagarre, avec un coup critique
 * (10 points puis relances explosives) si le vainqueur obtient un RU
 * de 0.
 */
class GrandTournoiDArtsMartiauxTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");
    private static final RandomSource TOUJOURS_1 = () -> 1;
    private static final RandomSource TOUJOURS_31 = () -> 31;

    @Test
    void laMissionNaccepteQuunSeulArrangeur() {
        assertThat(Missions.grandTournoiDArtsMartiaux().tailleEquipeMax()).isEqualTo(1);
        assertThat(Missions.grandTournoiDArtsMartiaux().evenementsParId()).containsKeys(
                "qualifications-debut", "qualifications-bagarre", "qualifications-bilan",
                "quarts-de-finale-bagarre", "demi-finales-bagarre",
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
                .filter(l -> l.contains("ne parvient pas à se relever. "
                        + "L’arrangeur a vaincu.")).count()).isEqualTo(4);
        // chaque debut de combat annonce les 14 points de vitalite de l'adversaire
        assertThat(textesDuJournal(execution).stream()
                .filter(l -> l.contains("a 14 de vitalité (base de compétence")).count())
                .isEqualTo(4);
    }

    @Test
    void lesDegatsInfligesAffichentLeCalculEtLaVitaliteRestante() {
        Character agent = agent();
        // qualifications (BC 30, MODO +20) : reussite majeure (jet 1, RU 1),
        // degats a mains nues : (FOR 5 - 3) + RU 1 = 3
        Mission mission = Missions.grandTournoiDArtsMartiauxRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(agent),
                script(1, 1, 1, 1, 1), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("a 14 de vitalité (base de compétence 30, MODO +20)."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Dégâts à mains nues : (FOR 5 - 3) + RU 1 = 3."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("L’arrangeur remporte la passe d’armes avec brio et "
                        + "inflige 3 de dégâts à son adversaire. Il lui reste 11 de vitalité et il "
                        + "vacille."));
    }

    @Test
    void leCoupCritiqueAuRUDe0ExploseLesDegats() {
        Character agent = agent();
        // qualifications : reussite critique (jet 30, RU 0) : coup critique de 10 points,
        // relance du de des unites : 5, total 15 >= 14 de vitalite ; la force reussit
        // ensuite (cible 100) et l'adversaire ne parvient pas a se relever
        Mission mission = Missions.grandTournoiDArtsMartiauxRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(agent),
                script(30, 5, 100, 1), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Coup critique (RU 0) : 10 points puis relances du dé "
                        + "des unités = 15 de dégâts."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("inflige 14 de dégâts à son adversaire. Il lui reste "
                        + "0 de vitalité"));
    }

    @Test
    void uneReussiteSimpleFaitBouclerLeCombatEtBlesseLadversaire() {
        Character agent = agent();
        // qualifications : reussite simple (jet 31, RU 1, degats 3), le combat boucle,
        // puis reussite majeure et force reussie, le reste du tournoi se joue en reussites majeures
        Mission mission = Missions.grandTournoiDArtsMartiauxRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(agent),
                script(31, 1, 1, 1, 1, 1, 1, 1, 1, 1), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        // la bagarre des qualifications a ete tentee deux fois avant la qualification
        assertThat(textesDuJournal(execution).stream()
                .filter(l -> l.contains("tente le test de Bagarre")).count())
                .isGreaterThanOrEqualTo(2);
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("L’arrangeur remporte la passe d’armes et inflige "
                        + "3 de dégâts à son adversaire. Il lui reste 11 de vitalité."));
    }

    @Test
    void ladversaireAMoinsDeVitalitePerdLeCombat() {
        Character agent = agent();
        // chaque round : reussite simple (jet 31, RU 1, degats 3) : 14 - 5 x 3 = 0 (dernier
        // round plafonne a 2)
        Mission mission = Missions.grandTournoiDArtsMartiauxRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(agent), TOUJOURS_31, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("L’adversaire n’a plus de vitalité : il ne parvient "
                        + "pas à se relever. L’arrangeur a vaincu."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Il lui reste 0 de vitalité"));
    }

    @Test
    void unEchecMajeurEnFinaleSuiviDunEchecDeForceElimineLarrangeur() {
        Character agent = agent();
        // les trois premieres phases se gagnent en reussites majeures, puis la finale
        // (BC 60, MODO -10, cible 70) : echec majeur a la bagarre (jet 95, RU 5, degats
        // de l'adversaire : (FOR 6 - 3) + RU 5 = 8), echec a la force de se relever (jet 100)
        Mission mission = Missions.grandTournoiDArtsMartiauxRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(agent),
                script(1, 1, 1, 1, 1, 1, 95, 100), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isFalse();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("encaisse un coup terrible"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Dégâts à mains nues : (FOR 6 - 3) + RU 5 = 8."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("subit 8 degats (vitalite restante : 2)"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("L’arrangeur ne parvient pas à se relever. Il est vaincu."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("L’arrangeur est éliminé du tournoi."));
        assertThat(agent.vitalite()).isEqualTo(2);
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
