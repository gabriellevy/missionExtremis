package com.extremis.web;

import com.extremis.db.ExecutionLogLineEntity;
import com.extremis.db.MissionExecutionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression : le controleur conserve l'entite de mission d'un tick a
 * l'autre, hors de toute transaction ; les lignes de journal ajoutees
 * entre deux sauvegardes n'ont pas encore d'identifiant et une simple
 * fusion les reinsertissait en base a chaque tick. Au rechargement
 * (redemarrage du serveur), le journal duplique s'affichait en entier
 * dans l'onglet Accueil sous la forme d'evenements repetes.
 */
@SpringBootTest(properties = {
        "mission.tick-rate-ms=3600000",
        "extremis.debug=true",
        "spring.profiles.active=test-rapide"
})
@Import(GameControllerIntegrationTest.FastMissions.class)
class DoublonsJournalAccueilTest {

    @Autowired
    private GameController controller;

    @Autowired
    private MissionExecutionRepository executions;

    @Autowired
    private PlatformTransactionManager gestionnaireTransactions;

    /**
     * Chaque appel au controleur s'execute dans sa propre transaction,
     * comme en production : l'entite de mission est detachee entre les
     * ticks.
     */
    @Test
    void lesLignesDeJournalEnBaseNeSeDupliquentPasEntreLesTicks() {
        controller.recrutementRapide("Alice");
        controller.lancementRapide();
        controller.avancerMissionEvenementSuivant();
        controller.avancerMissionEvenementSuivant();

        List<Long> ids = executions.findAll().stream().map(e -> e.getId()).toList();
        assertThat(ids).hasSize(1);

        List<ExecutionLogLineEntity> lignes = new TransactionTemplate(gestionnaireTransactions)
                .execute(tx -> new java.util.ArrayList<>(
                        executions.findById(ids.get(0)).orElseThrow().getLogLines()));

        assertThat(lignes).allSatisfy(ligne -> {
            assertThat(lignes.stream().filter(l -> l.getLineIndex() == ligne.getLineIndex()).count())
                    .as("la ligne d'index %d ne doit exister qu'une fois en base", ligne.getLineIndex())
                    .isEqualTo(1);
        });
    }
}
