package com.extremis.web;

import com.extremis.catalog.Missions;
import com.extremis.core.Character;
import com.extremis.core.Mission;
import com.extremis.db.MissionExecutionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "mission.tick-rate-ms=3600000",
        "spring.profiles.active=test-rapide"
})
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
@Import(RechercheArchePerdueWebTest.MissionDeTestConfig.class)
class RechercheArchePerdueWebTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GameService game;

    @Autowired
    private MissionExecutionRepository executions;

    @Test
    @Transactional
    void lesCoteriesInterditesSontRetireesDesChoixEtRefuseesAuLancement() throws Exception {
        game.saveQuickRecruit(new Character("test-cathare", "Alice").withCoterie("Cathare"));
        game.saveQuickRecruit(new Character("test-zaporogue", "Bob").withCoterie("zaporogues"));

        String html = mockMvc.perform(get("/").param("onglet", "missions"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(html).contains("value=\"test-cathare\"");
        assertThat(html).contains("non-envoyable");
        assertThat(html).contains("Cet arrangeur ne répond pas aux prérequis de la mission");
        assertThat(html).contains("value=\"test-zaporogue\"");
        assertThat(html).contains("data:image/jpeg;base64,");
        assertThat(html).contains("alt=\"À la recherche de l’arche perdue\"");

        mockMvc.perform(post("/mission/run")
                        .param("missionId", "recherche-arche-perdue")
                        .param("teamIds", "test-cathare"))
                .andExpect(status().is3xxRedirection());
        assertThat(executions.count()).isZero();

        mockMvc.perform(post("/mission/run")
                        .param("missionId", "recherche-arche-perdue")
                        .param("teamIds", "test-zaporogue"))
                .andExpect(status().is3xxRedirection());
        assertThat(executions.count()).isEqualTo(1);
    }

    @TestConfiguration
    static class MissionDeTestConfig {
        @Bean
        public Mission missionArcheRapide() {
            return Missions.rechercheDeLArchePerdueRapide();
        }
    }
}
