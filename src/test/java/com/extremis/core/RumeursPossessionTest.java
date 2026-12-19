package com.extremis.core;

import com.extremis.catalog.Missions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests de la mission "Rumeurs de possession démoniaque" (wiki, page du
 * même nom) : l'enquete puis les branches selon les moyens de l'equipe
 * (exorcisme, psychiatrie, meurtre ou abandon).
 */
class RumeursPossessionTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");
    private static final RandomSource TOUJOURS_100 = () -> 100;
    private static final RandomSource TOUJOURS_1 = () -> 1;

    @Test
    void laMissionReussitParLexorcismeSiUnArrangeurSaitExorciser() {
        Character exorciste = agent().withSpecialite("Exorcisme");
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(exorciste), TOUJOURS_1, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Un arrangeur sait pratiquer un exorcisme."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Le démon a été extrait de sa victime."));
        // l'apparence de la victime coute 2 de sang-froid, l'exorcisme 2 de plus
        assertThat(exorciste.sangFroid()).isEqualTo(6);
    }

    @Test
    void laMaitriseExorcismePermetAussiLaBrancheExorcisme() {
        Character exorciste = agent().withMaitrise("Exorcisme");
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(exorciste), TOUJOURS_1, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Un arrangeur sait pratiquer un exorcisme."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Le démon a été extrait de sa victime."));
    }

    @Test
    void laMissionReussitParLaPsychiatrieSansExorciste() {
        Character psychiatre = agent().withSpecialite("Psychiatre");
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(psychiatre), TOUJOURS_1, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("la victime sera internée."));
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Vous faites interner définitivement la malheureuse victime."));
        // 2 (victime) + 4 (psychiatrie)
        assertThat(psychiatre.sangFroid()).isEqualTo(4);
    }

    @Test
    void unArrangeurCruelPeutAssassinerLaVictime() {
        Character cruel = agent().withTrait(new Trait("Cruel", Set.of()));
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(cruel), TOUJOURS_1, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("a assassiné la malheureuse victime"));
        // la victime coute 2 de sang-froid, le meurtre n'en coute pas
        assertThat(cruel.sangFroid()).isEqualTo(8);
    }

    @Test
    void lechecDuMeurtreInflige2D10EtTermineLaMissionEnEchec() {
        Character cruel = agent().withSkill(Competence.DISCRETION, 40)
                .withTrait(new Trait("Cruel", Set.of()));
        // les deux premiers tests reussissent, la discretion du meurtre echoue
        RandomSource des = new RandomSource() {
            private int jets = 0;
            @Override
            public int roll() {
                jets++;
                return jets <= 2 || jets > 3 ? 1 : 100;
            }
        };
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(cruel), des, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isFinished()).isTrue();
        assertThat(execution.isReussie()).isFalse();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("perd 2D10 vitalité"));
        // les deux dés de dégâts valent 1, soit 2 dégâts au total
        assertThat(cruel.vitalite()).isEqualTo(8);
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Votre équipe n’a pas de quoi remplir la mission"));
    }

    @Test
    void uneEquipeSansSpecialisteAbandonneApresLApercuDeLaVictime() {
        Character amateur = agent();
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(amateur), TOUJOURS_1, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(execution.isFinished()).isTrue();
        assertThat(execution.isReussie()).isFalse();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("L’apparence horrible de la victime possédée coûte 2 de sang-froid"));
        assertThat(amateur.sangFroid()).isEqualTo(8);
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Votre équipe n’a pas de quoi remplir la mission"));
    }

    @Test
    void lechecCritiqueDuTestDeRagotExclutLeJoueur() {
        Character enqueteur = new Character("a", "Alice");
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(enqueteur), TOUJOURS_100, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(enqueteur.isExclu()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("s’est fait détester par tout le voisinage"));
        assertThat(execution.isReussie()).isFalse();
    }

    @Test
    void uneGrandeEquipeUtiliseLeMeilleurRagotEtPasseAuSuivant() {
        Character mauvais = new Character("b", "Bob");
        Character bon = agent();
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(mauvais, bon), TOUJOURS_1, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(1)))).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Tante Véréna tente le test de Ragot"));
    }

    private Character agent() {
        return new Character("v", "Tante Véréna")
                .withSkill(Competence.RAGOT, 50)
                .withSkill(Competence.ELOQUENCE, 50)
                .withSkill(Competence.FORCE_MENTALE, 50)
                .withSkill(Competence.INTELLIGENCE, 50)
                .withSkill(Competence.DISCRETION, 50);
    }

    private static java.util.List<String> textesDuJournal(MissionExecution execution) {
        return execution.logLines().stream().map(LigneJournal::texte).toList();
    }
}
