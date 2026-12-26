package com.extremis.web;

import com.extremis.core.Competence;
import com.extremis.core.EvtMission;
import com.extremis.core.Lieu;
import com.extremis.core.Mission;
import com.extremis.core.SimpleTest;
import com.extremis.db.MissionExecutionEntity;
import com.extremis.db.MissionExecutionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.ui.ConcurrentModel;
import org.springframework.ui.Model;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Une mission terminee n'est plus proposee dans la liste des missions
 * disponibles : elle reste visible uniquement dans les archives et sur
 * la page d'accueil. Seule une mission explicitement rejouable peut
 * etre tentee a nouveau apres un echec ; une mission rejouable
 * reussie n'est pas reproposee non plus.
 */
@SpringBootTest(properties = {
        "mission.tick-rate-ms=3600001",
        "extremis.debug=true",
        "spring.profiles.active=test-rapide"
})
@Import(MissionsReussiesNonReproposeesTest.MissionsDeTestConfig.class)
class MissionsReussiesNonReproposeesTest {

    @Autowired
    private GameController controller;

    @Autowired
    private MissionExecutionRepository executions;

    @Autowired
    private PlatformTransactionManager gestionnaireTransactions;

    @TestConfiguration
    static class MissionsDeTestConfig {
        @Bean
        public Mission missionPossessionRapide() {
            return com.extremis.catalog.Missions.rumeursDePossessionDemoniaqueRapide();
        }

        @Bean
        public Mission missionUnique() {
            return new Mission("mission-unique", "Mission unique", "brief", Lieu.PARIS_1ER,
                    List.of(Competence.DISCRETION),
                    List.of(
                            EvtMission.builder("epreuve", "Epreuve")
                                    .introduction("Une épreuve.")
                                    .duree(Duration.ofSeconds(1))
                                    .test(new SimpleTest(Competence.DISCRETION, -100))
                                    .succes(EvtMission.EffetReussite.builder()
                                            .texteSimple("Epreuve réussie.")
                                            .build())
                                    .echec(EvtMission.EffetEchec.builder()
                                            .texteSimple("Epreuve échouée.")
                                            .evenementSuivant("epreuve")
                                            .build())
                                    .build()));
        }
    }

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

    private Long lancerEtTerminer(String idMission, String recrue) {
        controller.recrutementRapide(recrue);
        controller.lancerMission(idMission, List.of("test-" + recrue));
        List<MissionExecutionEntity> enCours =
                executions.findAllByStatusOrderByIdAsc(MissionExecutionEntity.Status.IN_PROGRESS);
        Long idExecution = enCours.get(enCours.size() - 1).getId();
        controller.avancerMissionJusquAuBout();
        return idExecution;
    }

    @Test
    void uneMissionRejouableEchoueeResteProposableMaisPasSiElleEstReussie() {
        Long idExecution = lancerEtTerminer("possession", "Alice");

        // une mission rejouable terminee en echec reste proposable
        forcerReussie(idExecution, false);
        Model pageEchec = pageOngletMissions();
        assertThat(missionsDisponibles(pageEchec))
                .anyMatch(m -> m.id().equals("possession"));

        // une mission rejouable terminee et reussie n'est plus proposable
        forcerReussie(idExecution, true);
        Model pageReussie = pageOngletMissions();
        assertThat(missionsDisponibles(pageReussie))
                .noneMatch(m -> m.id().equals("possession"));

        // et elle n'apparait plus dans l'onglet Extremis -> Missions
        List<MissionListeView> liste = missionsListe(pageReussie);
        assertThat(liste)
                .noneMatch(m -> m.cible().equals(String.valueOf(idExecution)));

        // mais elle reste visible sur la page d'accueil, archivee
        Model pageAccueil = new ConcurrentModel();
        controller.accueil(pageAccueil, "accueil", null);
        List<MissionAccueilView> missionsAccueil =
                (List<MissionAccueilView>) pageAccueil.getAttribute("missionsAccueil");
        assertThat(missionsAccueil)
                .anySatisfy(m -> {
                    assertThat(m.id()).isEqualTo(idExecution);
                    assertThat(m.terminee()).isTrue();
                });
    }

    @Test
    void uneMissionNonRejouableTermineeEnEchecNestPlusProposee() {
        Long idExecution = lancerEtTerminer("mission-unique", "Bob");

        // meme terminee en echec, une mission non rejouable n'est
        // plus proposable
        forcerReussie(idExecution, false);
        Model page = pageOngletMissions();
        assertThat(missionsDisponibles(page))
                .noneMatch(m -> m.id().equals("mission-unique"));

        // et elle n'apparait plus dans l'onglet Extremis -> Missions
        List<MissionListeView> liste = missionsListe(page);
        assertThat(liste)
                .noneMatch(m -> m.cible().equals(String.valueOf(idExecution)));

        // mais elle reste visible sur la page d'accueil, archivee
        Model pageAccueil = new ConcurrentModel();
        controller.accueil(pageAccueil, "accueil", null);
        List<MissionAccueilView> missionsAccueil =
                (List<MissionAccueilView>) pageAccueil.getAttribute("missionsAccueil");
        assertThat(missionsAccueil)
                .anySatisfy(m -> {
                    assertThat(m.id()).isEqualTo(idExecution);
                    assertThat(m.terminee()).isTrue();
                });
    }
}
