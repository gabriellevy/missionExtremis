package com.extremis.core;

import java.util.List;

/**
 * Test de carac aidé, modifié par la possession d'une maîtrise (wiki,
 * page "Tests de caracs") : le personnage qui a la plus haute valeur de
 * la compétence effectue le test, gagne +10 pour chaque autre arrangeur
 * actif de l'équipe (abrévié "t-aide-Carac") et, en plus, le bonus donné
 * pour chaque arrangeur de l'équipe possédant la maîtrise.
 *
 * Exemple du schéma "t-aide-Perception-10 +20 par arrangeur ayant la
 * maîtrise botaniste" : cible + 10 par coéquipier actif + 20 par
 * arrangeur botaniste.
 */
public record TestAideMaitrise(Competence skill, int difficulty, String maitrise, int bonusParArrangeur)
        implements SkillTest {

    @Override
    public int target(Character character, List<Character> equipe) {
        long nombreDAides = equipe == null ? 0
                : equipe.stream()
                        .filter(Character::isActif)
                        .filter(membre -> !membre.equals(character))
                        .count();
        long nombreDAvecMaitrise = equipe == null ? 0
                : equipe.stream()
                        .filter(Character::isActif)
                        .filter(membre -> membre.maitrises().stream()
                                .anyMatch(m -> m.equalsIgnoreCase(maitrise())))
                        .count();
        return character.skillTarget(skill()) + difficulty()
                + (int) (10 * nombreDAides + bonusParArrangeur() * nombreDAvecMaitrise);
    }
}
