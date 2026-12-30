package com.extremis.db;

import com.extremis.core.Competence;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifie que Le Ratisseur (fiche wiki du perso skaven) est bien semé en
 * seed-14 avec ses competences, ses vices et vertus, sa spécialité,
 * ses maitrises, sa vitalite et son sang-froid.
 */
@SpringBootTest(properties = {
        "spring.profiles.active=test-rapide"
})
@Transactional
class LeRatisseurPersistanceTest {

    @Autowired
    private CharacterRepository repository;

    @Test
    void leRatisseurEstSemeEnSeed14() {
        CharacterEntity ratisseur = repository.findById("seed-14").orElseThrow();
        assertThat(ratisseur.getName()).isEqualTo("Le Ratisseur");
        assertThat(ratisseur.getCoterie()).isEqualTo("Skavens");
        assertThat(ratisseur.getCarriere()).isEqualTo("capitaine de péniche ferrailleur");
        assertThat(ratisseur.getSkillBase()).isEqualTo(30);
        assertThat(ratisseur.getSkills()).hasSize(13);
        assertThat(valeur(ratisseur, Competence.CHARME)).isEqualTo(-13);
        assertThat(valeur(ratisseur, Competence.COMMANDEMENT)).isEqualTo(5);
        assertThat(valeur(ratisseur, Competence.CREDIT_SOCIAL)).isEqualTo(-10);
        assertThat(valeur(ratisseur, Competence.ELOQUENCE)).isEqualTo(-3);
        assertThat(valeur(ratisseur, Competence.ENDURANCE)).isEqualTo(10);
        assertThat(valeur(ratisseur, Competence.EVALUATION)).isEqualTo(20);
        assertThat(valeur(ratisseur, Competence.FORCE)).isEqualTo(-15);
        assertThat(valeur(ratisseur, Competence.FORCE_MENTALE)).isEqualTo(-10);
        assertThat(valeur(ratisseur, Competence.HABILETE)).isEqualTo(20);
        assertThat(valeur(ratisseur, Competence.INTELLIGENCE)).isEqualTo(20);
        assertThat(valeur(ratisseur, Competence.MARCHANDAGE)).isEqualTo(22);
        assertThat(valeur(ratisseur, Competence.PERCEPTION)).isEqualTo(15);
        assertThat(valeur(ratisseur, Competence.PERIPLE)).isEqualTo(8);
        assertThat(ratisseur.getTraits()).extracting(CharacterTraitEntity::getName)
                .containsExactly("Lâche", "Travailleur", "Artificialiste");
        assertThat(ratisseur.getSpecialites()).extracting(CharacterSpecialiteEntity::getNom)
                .containsExactly("Égouts + 20");
        assertThat(ratisseur.getMaitrises()).extracting(CharacterMaitriseEntity::getNom)
                .containsExactly("Nyctalope", "Natation", "Cuisinier", "Mécanique",
                        "Navigation fluviale", "Résistance/Volonté");
        assertThat(ratisseur.getVitaliteDepart()).isEqualTo(14);
        assertThat(ratisseur.getVitalite()).isEqualTo(14);
        assertThat(ratisseur.getSangFroidDepart()).isEqualTo(15);
        assertThat(ratisseur.getSangFroid()).isEqualTo(15);
        assertThat(ratisseur.getDescription()).contains("péniche");
    }

    private static int valeur(CharacterEntity c, Competence competence) {
        return c.getSkills().stream()
                .filter(s -> s.getSkill() == competence)
                .findFirst().orElseThrow().getValue();
    }
}
