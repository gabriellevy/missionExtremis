package com.extremis.core;

/**
 * Liste de competences du wiki (page "Liste de competences").
 * Les competences de base : tous les personnages peuvent les utiliser,
 * meme sans entrainement, avec leur base de competences.
 */
public enum Competence {
    ANIMAUX("Animaux"),
    ARMES_CORPS_A_CORPS("Armes de corps a corps"),
    BAGARRE("Bagarre"),
    CHANCE("Chance"),
    CHARME("Charme"),
    COMMANDEMENT("Commandement"),
    CREDIT_SOCIAL("Crédit social"),
    DISCRETION("Discrétion"),
    ELOQUENCE("Éloquence"),
    ENDURANCE("Endurance"),
    EVALUATION("Évaluation"),
    FORCE("Force"),
    FORCE_MENTALE("Force mentale"),
    HABILETE("Habilete"),
    INTELLIGENCE("Intelligence"),
    INTIMIDATION("Intimidation"),
    INTUITION("Intuition"),
    MAGIE("Magie"),
    MARCHANDAGE("Marchandage"),
    MOUVEMENT("Mouvement"),
    PERCEPTION("Perception"),
    PERIPLE("Périple"),
    PROTECTION_DU_CONSUL("Protection du consul"),
    RAGOT("Ragot"),
    REFLEXES("Réflexes"),
    RICHESSE("Richesse"),
    SURVIE_EXTERIEUR("Survie en extérieur"),
    TIR("Tir"),
    TROMPERIE("Tromperie"),
    VIGILANCE("Vigilance"),
    VOLONTE("Volont\u00e9");

    private final String label;

    Competence(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
