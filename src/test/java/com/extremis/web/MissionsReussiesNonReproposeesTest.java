package com.extremis.web;

import com.extremis.core.Mission;
import com.extremis.db.MissionExecutionEntity;
import com.extremis.db.MissionExecutionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Une mission terminee et reussie n'est plus proposee dans la liste des
 * missions disponibles : elle reste visible uniquement dans les
 * archives et sur la page d'accueil. Une mission terminee en echec
 * reste, elle, repropodable.
 */
@SpringBootTest(properties = {
        "mission.tick-rate-ms=3600001",
        "extremis.debug=true",
        "spring.profiles.active=test-rapide"
})
@Import(GameControllerIntegrationTest.FastMissions.class)
class MissionsReussiesNonReproposeesTest {

    @Autowired
    private GameController controller;

    @Autowired
    private MissionExecutionRepository executions;

    @Autowired
    private PlatformTransactionManager gestionnaireTransactions;

    private Model pageOngletMissions() {
        Model model = new ConcurrentModel();
        controller.accueil(model, "missions", null);
        return model;
    }

    @SuppressWarnings("unchecked")
    private List<Mission> missionsDisponibles(Model model) {
        return (List<Mission>) model.getAttribute("missions");
    }

    @SuppressWarnings("unchecked")
    private List<MissionListeView> missionsListe(Model model) {
        return (List<MissionListeView>) model.getAttribute("missionsListe");
    }

    private void forcerReussie(Long idExecution, boolean reussie) {
        new TransactionTemplate(gestionnaireTransactions).execute(tx -> {
            MissionExecutionEntity entity = executions.findById(idExecution).orElseThrow();
            entity.setReussie(reussie);
            executions.save(entity);
            return null;
        });
    }

    @Test
    void uneMissionReussieNestPlusProposeeMaisResteDansLaListeArchivee() {
        controller.recrutementRapide("Alice");
        controller.lancementRapide();
        Long idExecution = executions
                .findAllByStatusOrderByIdAsc(MissionExecutionEntity.Status.IN_PROGRESS)
                .get(0)
                .getId();
        String idMission = executions.findById(idExecution).orElseThrow().getMissionId();
        controller.avancerMissionJusquAuBout();

        // une mission terminee en echec reste proposable
        forcerReussie(idExecution, false);
        Model pageEchec = pageOngletMissions();
        assertThat(missionsDisponibles(pageEchec))
                .anyMatch(m -> m.id().equals(idMission));

        // une mission terminee et reussie n'est plus proposable
        forcerReussie(idExecution, true);
        Model pageReussie = pageOngletMissions();
        assertThat(missionsDisponibles(pageReussie))
                .noneMatch(m -> m.id().equals(idMission));

        // mais elle reste visible dans la liste des missions, archivee
        List<MissionListeView> liste = missionsListe(pageReussie);
        assertThat(liste)
                .anySatisfy(m -> {
                    assertThat(m.cible()).isEqualTo(String.valueOf(idExecution));
                    assertThat(m.terminee()).isTrue();
                });
    }
}
