package com.extremis.core;

import java.util.ArrayList;
import java.util.List;

public final class Character {
    private final String id;
    private final String name;
    private final List<Trait> traits = new ArrayList<>();
    private final List<String> specialites = new ArrayList<>();
    private final List<String> maitrises = new ArrayList<>();
    private final List<String> sorts = new ArrayList<>();
    private final java.util.EnumMap<Competence, Integer> skills = new java.util.EnumMap<>(Competence.class);
    private final List<String> inventory = new ArrayList<>();
    private int skillBase = DEFAULT_SKILL_BASE;
    private int vitalite = VITALITE_DEFAUT;
    private int sangFroid = SANG_FROID_DEFAUT;
    private int vitaliteDepart = VITALITE_DEFAUT;
    private int sangFroidDepart = SANG_FROID_DEFAUT;
    private boolean alive = true;
    private boolean excluDeLAventure = false;
    private Lieu lieu;
    private String coterie;

    public static final int VITALITE_DEFAUT = 10;
    public static final int SANG_FROID_DEFAUT = 10;

    public static final int DEFAULT_SKILL_BASE = 30;

    public Character(String id, String name) {
        this.id = java.util.Objects.requireNonNull(id);
        this.name = java.util.Objects.requireNonNull(name);
    }

    public String id() { return id; }
    public String name() { return name; }
    public int vitalite() { return vitalite; }
    public int sangFroid() { return sangFroid; }
    public int vitaliteDepart() { return vitaliteDepart; }
    public int sangFroidDepart() { return sangFroidDepart; }
    public boolean isAlive() { return alive; }

    /**
     * Un personnage actif est vivant et toujours dans l'aventure :
     * seul un personnage actif peut tenter un test. Un personnage
     * chasse du quartier (echec critique) est exclu de l'aventure.
     */
    public boolean isActif() { return alive && !excluDeLAventure; }

    public boolean isExclu() { return excluDeLAventure; }
    public Lieu lieu() { return lieu; }
    public String coterie() { return coterie; }
    public List<Trait> traits() { return traits; }
    public List<String> specialites() { return specialites; }
    public List<String> maitrises() { return maitrises; }
    public List<String> sorts() { return sorts; }
    public List<String> inventory() { return inventory; }
    public int skillBase() { return skillBase; }

    public Character withSangFroid(int valeur) {
        this.sangFroid = valeur;
        return this;
    }

    public Character withVitaliteDepart(int valeur) {
        this.vitaliteDepart = valeur;
        return this;
    }

    public Character withSangFroidDepart(int valeur) {
        this.sangFroidDepart = valeur;
        return this;
    }

    public Character withSkillBase(int base) {
        this.skillBase = base;
        return this;
    }

    public Character withLieu(Lieu lieu) {
        this.lieu = lieu;
        return this;
    }

    public Character withCoterie(String coterie) {
        this.coterie = coterie;
        return this;
    }

    public Character withSkill(Competence skill, int value) {
        skills.put(skill, value);
        return this;
    }

    public Character withTrait(Trait trait) {
        traits.add(trait);
        return this;
    }

    public Character withSpecialite(String specialite) {
        specialites.add(specialite);
        return this;
    }

    public Character withMaitrise(String maitrise) {
        maitrises.add(maitrise);
        return this;
    }

    public Character withSort(String sort) {
        sorts.add(sort);
        return this;
    }

    public boolean hasSkill(Competence skill) {
        return skills.containsKey(skill);
    }

    public int skillValue(Competence skill) {
        return skills.getOrDefault(skill, 0);
    }

    /**
     * Cible effective d'un test de competence : base + valeur (wiki,
     * page "Base de competences"). Utilisee telle quelle par les tests en D100.
     */
    public int skillTarget(Competence skill) {
        return skillBase + skillValue(skill);
    }

    public void applyDamage(int amount) {
        vitalite = Math.max(0, vitalite - amount);
        if (vitalite == 0) {
            alive = false;
        }
    }

    public void heal(int amount) {
        if (alive) {
            vitalite = Math.min(Math.max(vitaliteDepart, VITALITE_DEFAUT), vitalite + amount);
        }
    }

    public void addItem(String item) {
        inventory.add(item);
    }

    public java.util.Map<Competence, Integer> skillsSnapshot() {
        return java.util.Map.copyOf(skills);
    }

    public void setVitalite(int value) {
        vitalite = Math.max(0, Math.min(Math.max(vitaliteDepart, VITALITE_DEFAUT), value));
    }

    public void setSangFroid(int value) {
        sangFroid = Math.max(0, value);
    }

    public void kill() {
        vitalite = 0;
        alive = false;
    }

    public void perteSangFroid(int perte) {
        sangFroid = Math.max(0, sangFroid - perte);
    }

    public void exclure() {
        excluDeLAventure = true;
    }

    public record EtatPersonnage(int vitalite, int sangFroid, boolean vivant, boolean exclu) {}

    public EtatPersonnage etatActuel() {
        return new EtatPersonnage(vitalite, sangFroid, alive, excluDeLAventure);
    }

    public void restaurer(EtatPersonnage etat) {
        this.vitalite = etat.vitalite();
        this.sangFroid = etat.sangFroid();
        this.alive = etat.vivant();
        this.excluDeLAventure = etat.exclu();
    }
}
