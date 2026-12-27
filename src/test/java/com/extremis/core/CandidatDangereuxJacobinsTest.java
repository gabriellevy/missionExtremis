package com.extremis.core;

import com.extremis.catalog.Missions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de la mission "Candidat dangereux au comité central des
 * jacobins" (wiki, page du même nom) : chaque étape réussie apporte un
 * avantage (+10) au test final de campagne politique, la mission est
 * interdite aux jacobins et l'échec du test de discrétion déclenche la
 * boîte générique "Passage à tabac".
 */
class CandidatDangereuxJacobinsTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void laMissionEstInterditeAuxJacobins() {
        Mission mission = Missions.candidatDangereuxAuComiteCentralDesJacobins();
        Character jacobin = agent().withCoterie("Jacobins");

        assertThat(mission.accepte(jacobin)).isFalse();
        assertThat(mission.accepte(agent().withCoterie("Templiers"))).isTrue();
        assertThat(mission.accepte(agent().withCoterie("aucune"))).isTrue();
    }

    @Test
    void chaqueEtapeReussieApporteUnAvantageAuTestFinal() {
        Character alice = agent();
        Character bob = agent("b", "Bob");
        Character carole = agent("c", "Carole");
        Mission mission = Missions.candidatDangereuxAuComiteCentralDesJacobinsRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(alice, bob, carole), script(1, 1, 1, 1, 1, 1, 1), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        // 50 d'intuition + 30 de base - 50 + 20 d'aide + 4 avantages de 10
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("(cible 100 sur D100)"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Emil Boukharine est élu"));
    }

    @Test
    void lesSpecialitesJournalismeEtOrateurFacilitentLeTestFinal() {
        Character polyvalent = agent()
                .withSkill(Competence.RAGOT, 100)
                .withSkill(Competence.EVALUATION, 100)
                .withSkill(Competence.ELOQUENCE, 100)
                .withSkill(Competence.COMMANDEMENT, 100)
                .withSkill(Competence.DISCRETION, 100)
                .withSkill(Competence.INTUITION, 100)
                .withSpecialite("Journalisme+20")
                .withSpecialite("Orateur");
        Mission mission = Missions.candidatDangereuxAuComiteCentralDesJacobinsRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(polyvalent), script(1, 1, 1, 1, 1, 1, 1), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        // intuition 100 + base 30 - 50 + 5 avantages (50) + 20 de
        // journalisme + 10 d'orateur = cible 160
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("(cible 160 sur D100)"));
        assertThat(execution.isReussie()).isTrue();
    }

    @Test
    void lechecDuTestDeDiscretionDeclencheLePassageATabac() {
        Character discret = agent().withSkill(Competence.RAGOT, -50)
                .withSkill(Competence.EVALUATION, -50)
                .withSkill(Competence.ELOQUENCE, -50)
                .withSkill(Competence.COMMANDEMENT, -50)
                .withSkill(Competence.DISCRETION, -50)
                .withSkill(Competence.REFLEXES, -50)
                .withSkill(Competence.MOUVEMENT, -50)
                .withSkill(Competence.BAGARRE, -50);
        Mission mission = Missions.candidatDangereuxAuComiteCentralDesJacobinsRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(discret), script(100, 100, 100, 100, 100, 100, 100, 5, 5), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("une bande de brutes vous tend une embuscade"));
        // les réflexes échouent, le mouvement échoue, la bagarre échoue :
        // défaite de la mission
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("se sont fait salement tabasser"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Les purges y commencent rapidement."));
        assertThat(execution.isFinished()).isTrue();
        assertThat(execution.isReussie()).isFalse();
    }

    @Test
    void laFuiteReussieDuPassageATabacPermetDeContinuerLaCampagne() {
        Character rusé = agent().withSkill(Competence.RAGOT, -50)
                .withSkill(Competence.EVALUATION, -50)
                .withSkill(Competence.ELOQUENCE, -50)
                .withSkill(Competence.COMMANDEMENT, -50)
                .withSkill(Competence.DISCRETION, -50)
                .withSkill(Competence.REFLEXES, 100)
                .withSkill(Competence.MOUVEMENT, 100)
                .withSkill(Competence.INTUITION, 100);
        Mission mission = Missions.candidatDangereuxAuComiteCentralDesJacobinsRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(rusé), script(100, 100, 100, 100, 100, 100, 100, 100, 1, 1), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("L’arrangeur a réussi à s’enfuir indemne."));
        assertThat(execution.isReussie()).isTrue();
    }

    @Test
    void lechecDuTestFinalProvoqueLEchecDeLaCampagne() {
        Character naive = agent().withSkill(Competence.RAGOT, 100)
                .withSkill(Competence.EVALUATION, 100)
                .withSkill(Competence.ELOQUENCE, 100)
                .withSkill(Competence.COMMANDEMENT, 100)
                .withSkill(Competence.DISCRETION, 100)
                .withSkill(Competence.INTUITION, -50);
        Mission mission = Missions.candidatDangereuxAuComiteCentralDesJacobinsRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(naive), script(1, 1, 1, 1, 1, 1, 100, 100, 100), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("La campagne vous échappe dans les derniers mètres."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Les purges y commencent rapidement."));
        assertThat(execution.isFinished()).isTrue();
        assertThat(execution.isReussie()).isFalse();
    }

    private Character agent() {
        return agent("a", "Alice");
    }

    private Character agent(String id, String nom) {
        Character personnage = new Character(id, nom)
                .withSkill(Competence.RAGOT, 50)
                .withSkill(Competence.EVALUATION, 50)
                .withSkill(Competence.ELOQUENCE, 50)
                .withSkill(Competence.FORCE_MENTALE, 50)
                .withSkill(Competence.COMMANDEMENT, 50)
                .withSkill(Competence.DISCRETION, 50)
                .withSkill(Competence.INTUITION, 50);
        return personnage;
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
