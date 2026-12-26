package com.extremis.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.ui.Model;
import org.springframework.ui.ConcurrentModel;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Les evenements d'une mission affiches sur la page d'accueil y
 * restent jusqu'a ce que le joueur ouvre la page de la mission pour
 * consulter son journal : visiter l'accueil ne consomme plus les
 * evenements, seule la visite de la page de la mission le fait.
 */
@SpringBootTest(properties = {
        "mission.tick-rate-ms=3600000",
        "extremis.debug=true",
        "spring.profiles.active=test-rapide"
})
@Import(GameControllerIntegrationTest.FastMissions.class)
class EvenementsAccueilTest {

    @Autowired
    private GameController controller;

    private Model page(String onglet) {
        Model model = new ConcurrentModel();
        controller.accueil(model, onglet, null);
        return model;
    }

    @SuppressWarnings("unchecked")
    private List<MissionAccueilView> missionsAccueil(Model model) {
        return (List<MissionAccueilView>) model.getAttribute("missionsAccueil");
    }

    @Test
    void lesEvenementsRestentSurLaccueilJusquaLaVisiteDeLaPageDeMission() {
        controller.recrutementRapide("Alice");
        controller.lancementRapide();
        controller.avancerMissionEvenementSuivant();

        Model premiereVisite = page("accueil");
        List<MissionAccueilView> recus = missionsAccueil(premiereVisite);
        assertThat(recus).hasSize(1);
        assertThat(recus.get(0).evenementsRecents()).isNotEmpty();

        // une seconde visite de l'accueil ne consomme pas les evenements
        Model secondeVisite = page("accueil");
        List<MissionAccueilView> recusApres = missionsAccueil(secondeVisite);
        assertThat(recusApres.get(0).evenementsRecents())
                .isEqualTo(recus.get(0).evenementsRecents());

        // la visite de la page de la mission consulte son journal
        Long idMission = recus.get(0).id();
        page(String.valueOf(idMission));

        Model troisiemeVisite = page("accueil");
        List<MissionAccueilView> recusVides = missionsAccueil(troisiemeVisite);
        assertThat(recusVides.get(0).evenementsRecents()).isEmpty();

        // nettoie : termine la mission pour ne pas laisser d'execution
        // en cours dans la base partagee par la classe de test
        controller.avancerMissionJusquAuBout();
    }
}
