package com.extremis.web;

import java.util.List;

/**
 * Mission (en cours ou terminee) presentee dans l'onglet Accueil :
 * son titre, son etat et les evenements survenus depuis que le joueur
 * a ouvert la page de la mission.
 */
public record MissionAccueilView(
        Long id,
        String titre,
        String illustration,
        boolean terminee,
        List<TeamMemberView> equipe,
        List<LigneJournalView> evenementsRecents,
        String tempsAvantProchainTest,
        Long secondesAvantProchainTest) {}
