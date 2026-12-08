package com.extremis.core;

import com.extremis.catalog.Missions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests de la mission "Recherche de champignons tonsegs" (wiki, page du
 * même nom) : le lieu est tiré au hasard parmi les lieux sombres et
 * humides, montagneux ou rocheux, au bord d'une rivière ; le trajet est
 * un test de périple dont l'échec critique déclenche la boîte "Marche
 * épuisante" ; la recherche est un test de perception aidé (+20 par
 * arrangeur botaniste) dont l'échec critique empoisonne l'équipe.
 */
class RechercheChampignonsTonsegsTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void leLieuEstTireAuHasardParmiLesLieuxCorrespondantsALaDescription() {
        Set<Lieu> lieuxVus = new java.util.HashSet<>();
        for (int i = 0; i < 100; i++) {
            Mission mission = Missions.rechercheDeChampignonsTonsegsRapide();
            Lieu lieu = mission.lieu();
            assertThat(lieu.correspond(Lieu.Aspect.SOMBRE, Lieu.Aspect.HUMIDE,
                    Lieu.Aspect.BORD_RIVIERE)).isTrue();
            assertThat(lieu.correspond(Lieu.Aspect.MONTAGNEUX)
                    || lieu.correspond(Lieu.Aspect.ROCHEUX)).isTrue();
            lieuxVus.add(lieu);
        }
        assertThat(lieuxVus.size()).isGreaterThan(1);
    }

    @Test
    void uneDescriptionSansLieuCorrespondantEstRejetee() {
        assertThatThrownBy(() -> Lieu.auHasard(lieu -> false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void lePeripleEtLaPerceptionReussisMenentALaVictoire() {
        Character agent = agent();
        // périple (cible 80) puis perception aidée (cible 70) réussissent
        Mission mission = Missions.rechercheDeChampignonsTonsegsRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(agent), script(69, 69), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("champignons tonsegs pour reprendre les recherches"));
    }

    @Test
    void laPerceptionEstAideeParLesArrangeursBotanistes() {
        Character alice = agent().withMaitrise("Botaniste");
        Character bob = agent().withMaitrise("Botaniste");
        // perception aidée : base 30 + perception 50 - 10 + 10 pour le
        // coéquipier + 20 par botaniste (2) = cible 120
        Mission mission = Missions.rechercheDeChampignonsTonsegsRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(alice, bob), script(1, 100), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("(cible 120 sur D100)"));
    }

    @Test
    void lechecSimpleDeLaPerceptionFaitEchouerLaMission() {
        Character agent = agent();
        // le périple réussit, la perception (cible 70) échoue simplement
        Mission mission = Missions.rechercheDeChampignonsTonsegsRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(agent), script(1, 100), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isFinished()).isTrue();
        assertThat(execution.isReussie()).isFalse();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("c'est un échec complet"));
    }

    @Test
    void lechecCritiqueDuPeripleDeclencheLaMarcheEpuisante() {
        Character agent = agent().withSkill(Competence.PERIPLE, 0)
                .withSkill(Competence.FORCE_MENTALE, 0);
        // échec critique au périple (cible 30) : la boîte "Marche
        // épuisante" s'enchaîne (périple, endurance, force mentale,
        // puis périple réussi avec le bonus de +20), puis la recherche
        Mission mission = Missions.rechercheDeChampignonsTonsegsRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(agent), script(100, 100, 100, 100, 1, 1), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("du mal à trouver le lieu"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Le froid vous terrasse"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("champignons tonsegs pour reprendre les recherches"));
    }

    @Test
    void lechecCritiqueDeLaPerceptionEmpoisonneLEquipe() {
        Character agent = agent().withSkill(Competence.PERCEPTION, 0)
                .withSkill(Competence.ENDURANCE, 0);
        // le périple réussit, la perception (cible 20) est un échec
        // critique : l'empoisonnement (endurance, cible 30) échoue
        // aussi de manière critique (3D6 de vitalité) et tue l'arrangeur
        Mission mission = Missions.rechercheDeChampignonsTonsegsRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(agent), script(1, 100, 100, 5, 5, 5), START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isFinished()).isTrue();
        assertThat(execution.isReussie()).isFalse();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("s'empoisonnent"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("3D6"));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("succombe"));
    }

    private Character agent() {
        return new Character("a", "Alice")
                .withSkill(Competence.PERIPLE, 50)
                .withSkill(Competence.PERCEPTION, 50)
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
