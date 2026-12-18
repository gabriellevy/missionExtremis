package com.extremis.core;

import com.extremis.catalog.Missions;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MissionExecutionTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");
    private static final RandomSource ALWAYS_HIGH = () -> 100;
    private static final RandomSource ALWAYS_LOW = () -> 1;

    @Test
    void lIntroductionSAfficheDesLeDebutEtLEffetApresLaDuree() {
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(agent()), ALWAYS_HIGH, START);

        // premiere duree : l'introduction du premier evenement est publiee,
        // pas encore son effet
        assertThat(execution.advance(START)).isFalse();
        assertThat(textesDuJournal(execution)).anyMatch(l -> l.contains("=== Recherche du cas ==="));
        assertThat(textesDuJournal(execution)).noneMatch(l -> l.contains("tente le test"));
    }

    @Test
    void unTestNeSAfficheQuApresLaDureeDeLEvenement() {
        Mission mission = Missions.rumeursDePossessionDemoniaque();
        RandomSource deEchecSimple = () -> 91;
        MissionExecution execution = MissionExecution.start(mission, List.of(agent()), deEchecSimple, START);

        assertThat(execution.advance(START.plus(Duration.ofHours(6)).minusSeconds(1))).isFalse();
        assertThat(textesDuJournal(execution)).noneMatch(l -> l.contains("tente le test de Ragot"));

        assertThat(execution.advance(START.plus(Duration.ofHours(6)))).isFalse();
        assertThat(textesDuJournal(execution)).anyMatch(l -> l.contains("tente le test de Ragot"));
    }

    @Test
    void leMeilleurPJEnCompetenceTenteLeTest() {
        Character menteur = new Character("a", "Alice").withSkill(Competence.RAGOT, 60);
        Character amateur = new Character("b", "Bob").withSkill(Competence.RAGOT, 10);
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(amateur, menteur), ALWAYS_LOW, START);

        execution.advance(START.plus(Duration.ofDays(1)));
        assertThat(textesDuJournal(execution)).anyMatch(l -> l.startsWith("[") && l.contains("Alice tente le test de Ragot"));
    }

    @Test
    void laReussiteDAmenEvenementsSuivantJusquaLaVictoire() {
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission,
                List.of(agent().withSpecialite("Exorcisme")), ALWAYS_LOW, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(365)))).isTrue();
        assertThat(execution.isReussie()).isTrue();
        assertThat(textesDuJournal(execution))
                .anyMatch(l -> l.contains("Vous avez trouvé la victime"));
    }

    @Test
    void unEchecCritiqueExclutLeJoueurDeLAventure() {
        Character menteur = new Character("a", "Alice").withSkill(Competence.RAGOT, 0);
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(menteur), ALWAYS_HIGH, START);

        execution.advance(START.plus(Duration.ofDays(1)));
        assertThat(menteur.isExclu()).isTrue();
        assertThat(textesDuJournal(execution)).anyMatch(l -> l.contains("est exclu de l'aventure"));
    }

    @Test
    void lechecSimpleRecommenceLaBoucleSansExclusion() {
        // cible 50 : un seul jet a 51 (echec simple, pas d'exclusion)
        RandomSource deUnique = new RandomSource() {
            private boolean joue = false;
            @Override
            public int roll() {
                if (!joue) { joue = true; return 51; }
                return 11;
            }
        };
        Character menteur = new Character("a", "Alice").withSkill(Competence.RAGOT, 0);
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(menteur), deUnique, START);

        // on n'avance que d'une duree d'evenement : un seul passage resolu
        execution.advance(START.plus(Duration.ofSeconds(1)));
        assertThat(menteur.isExclu()).isFalse();
        assertThat(execution.isFinished()).isFalse();
        // l'evenement suivant est a nouveau "recherche-du-cas"
        assertThat(execution.evenementCourant()).isEqualTo("recherche-du-cas");
        // l'introduction du nouveau passage est deja publiee
        assertThat(textesDuJournal(execution))
                .filteredOn(l -> l.contains("=== Recherche du cas ==="))
                .hasSize(2);
        // deuxieme passage : le de de 11 reussit, la boucle s'arrete
        execution.advance(START.plus(Duration.ofSeconds(2)));
        assertThat(execution.evenementCourant()).isEqualTo("convaincre-la-famille");
        assertThat(textesDuJournal(execution))
                .filteredOn(l -> l.contains("=== Recherche du cas ==="))
                .hasSize(2);
    }

    @Test
    void lEquipeEntierementExclueTermineLaMissionEnEchec() {
        Character menteur = new Character("a", "Alice").withSkill(Competence.RAGOT, 0);
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(menteur), ALWAYS_HIGH, START);

        assertThat(execution.advance(START.plus(Duration.ofDays(365)))).isTrue();
        assertThat(execution.isFinished()).isTrue();
        assertThat(execution.isReussie()).isFalse();
    }

    @Test
    void advanceEstIdempotentDansLeMemeTick() {
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        MissionExecution execution = MissionExecution.start(mission, List.of(agent()), ALWAYS_HIGH, START);
        execution.advance(START);
        int lignes = textesDuJournal(execution).size();
        execution.advance(START);
        assertThat(textesDuJournal(execution)).hasSize(lignes);
    }

    @Test
    void laLigneDeTestPorteLeJetDeDeuxDes() {
        Mission mission = Missions.rumeursDePossessionDemoniaqueRapide();
        // jet fixe a 73 : dizaines 7, unites 3
        RandomSource deFixe = new RandomSource() {
            @Override
            public int roll() {
                return 73;
            }

            @Override
            public JetDes jetD100() {
                return JetDes.d100(73);
            }
        };
        MissionExecution execution = MissionExecution.start(mission, List.of(agent()), deFixe, START);
        execution.advance(START.plus(Duration.ofDays(1)));

        assertThat(execution.logLines())
                .filteredOn(LigneJournal::aUnJet)
                .isNotEmpty()
                .allSatisfy(l -> {
                    assertThat(l.texte()).contains("obtient un 73");
                    assertThat(l.jet()).isEqualTo(new JetDes(7, 3));
                });
        // les autres lignes (titres, introductions) n'ont pas de jet
        assertThat(execution.logLines())
                .filteredOn(l -> !l.aUnJet())
                .isNotEmpty();
    }

    private Character agent() {
        return new Character("a", "Alice")
                .withSkill(Competence.DISCRETION, 50)
                .withSkill(Competence.ARMES_CORPS_A_CORPS, 50)
                .withSkill(Competence.RAGOT, 40)
                .withSkill(Competence.ELOQUENCE, 40)
                .withSkill(Competence.FORCE_MENTALE, 40)
                .withSkill(Competence.VIGILANCE, 40)
                .withSkill(Competence.MAGIE, 40);
    }

    private static java.util.List<String> textesDuJournal(MissionExecution execution) {
        return execution.logLines().stream().map(LigneJournal::texte).toList();
    }
}
