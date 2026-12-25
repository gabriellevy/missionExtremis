package com.extremis.core;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Une mission (wiki, page "Missions") : une succession d'evenements
 * dont les reussites ou echecs menent a d'autres evenements jusqu'a
 * l'echec ou la reussite finale. Chaque titre est une balise pouvant
 * etre ciblee par un "Aller a". Une mission rejouable peut etre
 * relancee apres un echec ; une mission non rejouable, une fois
 * terminee (reussie ou echouee), n'est plus proposee au joueur.
 */
public record Mission(String id, String titre, String brief, Lieu lieu,
                      List<Competence> competencesCritiques, List<EvtMission> evenements,
                      Set<String> coteriesInterdites, boolean rejouable) {

    public Mission(String id, String titre, String brief, Lieu lieu,
                   List<Competence> competencesCritiques, List<EvtMission> evenements) {
        this(id, titre, brief, lieu, competencesCritiques, evenements, Set.of(), false);
    }

    public Mission(String id, String titre, String brief, Lieu lieu,
                   List<Competence> competencesCritiques, List<EvtMission> evenements,
                   Set<String> coteriesInterdites) {
        this(id, titre, brief, lieu, competencesCritiques, evenements, coteriesInterdites, false);
    }

    public Mission {
        evenements = List.copyOf(evenements);
        competencesCritiques = List.copyOf(competencesCritiques);
        coteriesInterdites = Set.copyOf(coteriesInterdites);
    }

    public boolean accepte(Character personnage) {
        String coterie = normaliserCoterie(personnage.coterie());
        return coterie == null || coteriesInterdites.stream()
                .map(Mission::normaliserCoterie)
                .noneMatch(coterie::equals);
    }

    private static String normaliserCoterie(String coterie) {
        if (coterie == null) {
            return null;
        }
        String normalisee = coterie.toLowerCase(Locale.ROOT);
        return normalisee.endsWith("s")
                ? normalisee.substring(0, normalisee.length() - 1) : normalisee;
    }

    public EvtMission evenement(String id) {
        return evenements.stream()
                .filter(e -> e.id().equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Evenement inconnu : " + id));
    }

    public Map<String, EvtMission> evenementsParId() {
        return evenements.stream().collect(Collectors.toMap(EvtMission::id, Function.identity()));
    }
}
