package com.extremis.core;

import com.extremis.catalog.Missions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RechercheArchePerdueTest {
    private static final Instant DEBUT = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void laMissionEstSitueeATanisEtRespecteLesCoteriesInterdites() {
        Mission mission = Missions.rechercheDeLArchePerdueRapide();

        assertThat(mission.titre()).isEqualTo("À la recherche de l’arche perdue");
        assertThat(mission.lieu()).isEqualTo(Lieu.TANIS);
        assertThat(mission.accepte(new Character("a", "Alice").withCoterie("Cathare"))).isFalse();
        assertThat(mission.accepte(new Character("b", "Bob").withCoterie("templiers"))).isFalse();
        assertThat(mission.accepte(new Character("c", "Chloé").withCoterie("Conquistadors"))).isFalse();
        assertThat(mission.accepte(new Character("d", "David").withCoterie("zaporogues"))).isTrue();
        assertThat(mission.accepte(new Character("e", "Eve"))).isTrue();
    }

    @Test
    void tousLesEmbranchementsPointentVersUnEvenementExistant() {
        Mission mission = Missions.rechercheDeLArchePerdueRapide();

        assertThat(mission.evenementsParId()).hasSize(mission.evenements().size());
        for (EvtMission evenement : mission.evenements()) {
            evenement.succes().ifPresent(succes -> {
                destinationExiste(mission, succes.evenementSuivant());
                destinationExiste(mission, succes.evenementSuivantSuperieur());
            });
            evenement.echec().ifPresent(echec -> {
                destinationExiste(mission, echec.evenementSuivant());
                destinationExiste(mission, echec.evenementSuivantCritique());
                destinationExiste(mission, echec.evenementSuivantSuperieur());
            });
            evenement.branches().forEach(branche -> destinationExiste(mission, branche.evenementSuivant()));
            evenement.branchesEtat().forEach(branche -> destinationExiste(mission, branche.evenementSuivant()));
        }
    }

    @Test
    void uneReussiteSuperieureInitialeEviteLeCombatPourLeMedaillon() {
        MissionExecution execution = MissionExecution.start(Missions.rechercheDeLArchePerdueRapide(),
                List.of(agent()), script(10, 50, 50), DEBUT);

        assertThat(execution.advance(DEBUT.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("Le médaillon trouvé en premier"));
        assertThat(textes(execution)).noneMatch(texte -> texte.contains("Combat contre un cuadrilla"));
    }

    @Test
    void uneReussiteSimpleInitialeDeclencheLeCombatPuisLeVoyage() {
        MissionExecution execution = MissionExecution.start(Missions.rechercheDeLArchePerdueRapide(),
                List.of(agent()), script(49, 1, 1, 1, 1, 51, 51), DEBUT);

        assertThat(execution.advance(DEBUT.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("Combat contre un cuadrilla"));
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("Le médaillon repris"));
    }

    @Test
    void unEchecSuperieurInitialLanceLaCourseEtUnRetardPeutFaireEchouerLaMission() {
        MissionExecution execution = MissionExecution.start(Missions.rechercheDeLArchePerdueRapide(),
                List.of(agent()), script(91, 90), DEBUT);

        assertThat(execution.advance(DEBUT.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isFalse();
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("La course contre les conquistadors"));
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("arrivent trop tard"));
    }

    @Test
    void unEchecSimpleInitialRelanceLaRechercheDuMedaillon() {
        MissionExecution execution = MissionExecution.start(Missions.rechercheDeLArchePerdueRapide(),
                List.of(agent()), script(51, 10, 50, 50), DEBUT);

        assertThat(execution.advance(DEBUT.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textes(execution))
                .filteredOn(texte -> texte.startsWith("=== Recherche du médaillon à "))
                .hasSize(2);
    }

    @Test
    void laMaitriseDuTesteurEtLesCoequipiersModifientLaCible() {
        Character alice = agent().withMaitrise("Archéologie").withMaitrise("Archéologie");
        Character bob = new Character("b", "Bob");
        MissionExecution execution = MissionExecution.start(Missions.rechercheDeLArchePerdueRapide(),
                List.of(alice, bob), script(75), DEBUT);

        assertThat(execution.advance(DEBUT.plusSeconds(1))).isFalse();
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("cible 100 sur D100"));
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("découvrent où est le médaillon"));
    }

    @Test
    void uneSeuleReussiteCollectiveSuffitMaisLesAutresArrangeursSontCaptures() {
        Character alice = agent("a", "Alice");
        Character bob = agent("b", "Bob");
        MissionExecution execution = MissionExecution.start(Missions.rechercheDeLArchePerdueRapide(),
                List.of(alice, bob), script(91, 50, 61, 21, 1), DEBUT);

        assertThat(execution.advance(DEBUT.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(alice.isExclu()).isTrue();
        assertThat(bob.isExclu()).isFalse();
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("est capturé par les conquistadors"));
    }

    @Test
    void laMissionEchoueSiTousLesArrangeursEchouentAuVolCollectif() {
        Character alice = agent("a", "Alice");
        Character bob = agent("b", "Bob");
        MissionExecution execution = MissionExecution.start(Missions.rechercheDeLArchePerdueRapide(),
                List.of(alice, bob), script(91, 50, 61, 21, 22), DEBUT);

        assertThat(execution.advance(DEBUT.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isFalse();
        assertThat(alice.isExclu()).isTrue();
        assertThat(bob.isExclu()).isTrue();
    }

    @Test
    void unEchecDeDiscretionApresRetardDeclencheLeCombatPourLArche() {
        Character agent = agent();
        agent.addItem("Pistolet");
        MissionExecution execution = MissionExecution.start(Missions.rechercheDeLArchePerdueRapide(),
                List.of(agent()), script(10, 90, 50, 90, 1, 1, 1), DEBUT);

        assertThat(execution.advance(DEBUT.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("Prendre l’arche discrètement"));
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("L’arche reprise"));
    }

    private static void destinationExiste(Mission mission, String destination) {
        if (destination != null) {
            assertThat(mission.evenementsParId()).containsKey(destination);
        }
    }

    private static Character agent() {
        return agent("a", "Alice");
    }

    private static Character agent(String id, String nom) {
        return new Character(id, nom)
                .withSkill(Competence.RAGOT, 50)
                .withSkill(Competence.PERIPLE, 50)
                .withSkill(Competence.PERCEPTION, 50)
                .withSkill(Competence.DISCRETION, 0)
                .withSkill(Competence.CHANCE, 50)
                .withSkill(Competence.TIR, 50)
                .withSkill(Competence.ARMES_CORPS_A_CORPS, 50);
    }

    private static RandomSource script(int... jets) {
        return new RandomSource() {
            private int index;

            @Override
            public int roll() {
                return jets[Math.min(index++, jets.length - 1)];
            }
        };
    }

    private static List<String> textes(MissionExecution execution) {
        return execution.logLines().stream().map(LigneJournal::texte).toList();
    }
}
