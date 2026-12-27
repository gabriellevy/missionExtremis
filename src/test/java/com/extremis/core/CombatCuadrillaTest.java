package com.extremis.core;

import com.extremis.catalog.BoitesEvenementsGeneriques;
import com.extremis.catalog.BoitesEvenementsGeneriques.Boite;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CombatCuadrillaTest {
    private static final Instant DEBUT = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void leCombatContinueTantQuIlResteDesConquistadors() {
        Character agent = agentAvecArme();
        Mission mission = missionDeCombat();
        MissionExecution execution = MissionExecution.start(mission, List.of(agent),
                script(3, 51, 51, 10, 6), DEBUT);

        assertThat(execution.advance(DEBUT.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textes(execution))
                .anyMatch(texte -> texte.contains("La cuadrilla compte 3 conquistadors"))
                .anyMatch(texte -> texte.contains("1D6 : 6 → 1 "));
        assertThat(textes(execution))
                .filteredOn(texte -> texte.startsWith("=== Corps à corps à "))
                .hasSize(2);
    }

    @Test
    void leJetAleatoireAfficheLeResultatEtLeNombreRestant() {
        MissionExecution execution = MissionExecution.start(missionDeCombat(), List.of(agentAvecArme()),
                script(6, 10, 4), DEBUT);

        assertThat(execution.advance(DEBUT.plusSeconds(1))).isFalse();
        assertThat(textes(execution)).anyMatch(texte -> texte.endsWith(
                "1D6 : 4 → 4 conquistadors sont abattus. Il reste 2 conquistadors."));
        assertThat(textes(execution)).noneMatch(texte -> texte.contains("1D6 conquistadors"));
        assertThat(execution.compteurs()).containsEntry("test-conquistadors", 2);
    }

    @Test
    void leTestDeCorpsACorpsAttendQuinzeMinutes() {
        Mission mission = missionDeCombat();
        MissionExecution execution = MissionExecution.start(mission, List.of(agentAvecArme()),
                script(1, 81, 11), DEBUT);
        Instant debutCorpsACorps = DEBUT.plusSeconds(1);

        assertThat(mission.evenement("test-corps-a-corps").duree()).isEqualTo(Duration.ofMinutes(15));
        assertThat(execution.advance(debutCorpsACorps)).as(textes(execution).toString()).isFalse();
        assertThat(execution.advance(debutCorpsACorps.plus(Duration.ofMinutes(15)).minusSeconds(1))).isFalse();
        assertThat(textes(execution)).noneMatch(texte -> texte.contains("tente le test de Armes de corps a corps"));

        assertThat(execution.advance(debutCorpsACorps.plus(Duration.ofMinutes(15)))).isTrue();
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("tente le test de Armes de corps a corps"));
    }

    @Test
    void sansArmeChaqueArrangeurTenteChanceEtUnEchecSuperieurInflige4D10() {
        Character alice = new Character("a", "Alice")
                .withSkill(Competence.CHANCE, 0)
                .withSkill(Competence.ARMES_CORPS_A_CORPS, 0);
        Character bob = new Character("b", "Bob")
                .withSkill(Competence.CHANCE, 0)
                .withSkill(Competence.ARMES_CORPS_A_CORPS, 50);
        MissionExecution execution = MissionExecution.start(missionDeCombat(), List.of(alice, bob),
                script(1, 91, 10, 10, 10, 10, 1, 1, 1), DEBUT);

        assertThat(execution.advance(DEBUT.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(alice.isAlive()).isFalse();
        assertThat(bob.isAlive()).isTrue();
        assertThat(textes(execution)).anyMatch(texte -> texte.contains("4D10 degats (40"));
    }

    private static Mission missionDeCombat() {
        Boite boite = BoitesEvenementsGeneriques.combatContreUnCuadrilla(
                "test", Duration.ofSeconds(1), "victoire");
        List<EvtMission> evenements = new ArrayList<>(boite.evenements());
        evenements.add(EvtMission.builder("victoire", "Victoire")
                .effet("La cuadrilla est vaincue.")
                .succes(EvtMission.EffetReussite.builder()
                        .evenementSuivant(null)
                        .build())
                .build());
        return new Mission("combat-cuadrilla-test", "Combat contre un cuadrilla", "Combat",
                Lieu.TANIS, List.of(), evenements);
    }

    private static Character agentAvecArme() {
        Character agent = new Character("a", "Alice")
                .withSkill(Competence.TIR, 50)
                .withSkill(Competence.ARMES_CORPS_A_CORPS, 50)
                .withSkill(Competence.CHANCE, 50);
        agent.addItem("Pistolet");
        return agent;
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
