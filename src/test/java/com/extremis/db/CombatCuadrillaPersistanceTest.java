package com.extremis.db;

import com.extremis.catalog.Missions;
import com.extremis.core.Character;
import com.extremis.core.Mission;
import com.extremis.core.MissionExecution;
import com.extremis.web.GameService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "mission.tick-rate-ms=3600000",
        "spring.profiles.active=test-rapide"
})
@Import(CombatCuadrillaPersistanceTest.MissionDeTestConfig.class)
class CombatCuadrillaPersistanceTest {
    private static final Instant DEBUT = Instant.parse("2026-01-01T00:00:00Z");

    @Autowired
    private GameService game;

    @Autowired
    private MissionExecutionRepository executions;

    @Autowired
    private Mission mission;

    @Test
    @Transactional
    void leNombreDeConquistadorsSurvitAuRechargement() {
        Character agent = new Character("test-combat", "Alice");
        game.saveQuickRecruit(agent);
        MissionExecutionEntity entity = game.startMission(mission, List.of(agent), DEBUT);
        MissionExecution execution = game.rebuild(entity).orElseThrow();
        execution.reprendre("arche-combat-medaillon-attaque", DEBUT.plusSeconds(1),
                Map.of(), execution.logLines(), Map.of("arche-combat-medaillon-conquistadors", 4));
        game.saveProgress(entity, execution, DEBUT);

        MissionExecutionEntity rechargee = executions.findById(entity.getId()).orElseThrow();
        MissionExecution repris = game.rebuild(rechargee).orElseThrow();

        assertThat(repris.compteurs())
                .containsEntry("arche-combat-medaillon-conquistadors", 4);
        assertThat(repris.evenementCourant()).isEqualTo("arche-combat-medaillon-attaque");
    }

    @TestConfiguration
    static class MissionDeTestConfig {
        @Bean
        public Mission missionArcheRapide() {
            return Missions.rechercheDeLArchePerdueRapide();
        }
    }
}
