package com.extremis.core;

import java.util.List;

/**
 * Test de carac aidé, modifié par la possession d'une spécialité (wiki,
 * page "Tests de caracs", nomenclature "t_aide_Carac_Spécialité1,
 * Spécialité2") : le personnage qui a la plus haute valeur de la
 * compétence effectue le test, gagne +10 pour chaque autre arrangeur
 * actif de l'équipe et, en plus, la valeur de chaque spécialité
 * possédée parmi celles listées (par exemple "Tromperie+10" ajoute 10 ;
 * sans valeur explicite, une spécialité apporte +10).
 */
public record TestAideSpecialiteDuTesteur(Competence skill, int difficulty,
                                         List<String> specialites) implements SkillTest {

    public TestAideSpecialiteDuTesteur {
        specialites = List.copyOf(specialites);
    }

    @Override
    public int target(Character character, List<Character> equipe) {
        long nombreDAides = equipe == null ? 0
                : equipe.stream()
                        .filter(Character::isActif)
                        .filter(membre -> !membre.equals(character))
                        .count();
        int bonusSpecialites = character.specialites().stream()
                .mapToInt(this::valeurDeLaSpecialite)
                .sum();
        return character.skillTarget(skill()) + difficulty()
                + (int) (10 * nombreDAides) + bonusSpecialites;
    }

    private int valeurDeLaSpecialite(String specialite) {
        String nom = specialite.trim();
        int indexValeur = nom.indexOf('+');
        String nomCourt = (indexValeur >= 0 ? nom.substring(0, indexValeur) : nom).trim();
        for (String recherchee : specialites) {
            if (nomCourt.equalsIgnoreCase(recherchee.trim())) {
                if (indexValeur >= 0) {
                    try {
                        return Integer.parseInt(nom.substring(indexValeur + 1).trim());
                    } catch (NumberFormatException e) {
                        return 10;
                    }
                }
                return 10;
            }
        }
        return 0;
    }
}
