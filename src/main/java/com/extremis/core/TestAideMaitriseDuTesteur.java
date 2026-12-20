package com.extremis.core;

import java.util.List;

public record TestAideMaitriseDuTesteur(Competence skill, int difficulty, String maitrise,
                                        int bonusParNiveau) implements SkillTest {
    @Override
    public int target(Character character, List<Character> equipe) {
        long nombreDAides = equipe == null ? 0 : equipe.stream()
                .filter(Character::isActif)
                .filter(membre -> !membre.equals(character))
                .count();
        long niveau = character.maitrises().stream()
                .filter(m -> m.equalsIgnoreCase(maitrise()))
                .count();
        return character.skillTarget(skill()) + difficulty()
                + (int) (10 * nombreDAides + bonusParNiveau() * niveau);
    }
}
