package com.extremis.web;

import com.extremis.core.Mission;

/**
 * Mission (disponible ou active) presentee dans la liste repliable de
 * l'onglet Missions : la liste n'affiche par defaut que sa vignette et
 * son titre ; la description complete s'ouvre en cliquant sur le titre.
 * cible vaut l'identifiant de la mission pour les disponibles et
 * l'identifiant d'execution pour les missions en cours ; definition est
 * la definition de la mission, ou null pour une mission en cours dont
 * la definition a disparu du catalogue ; envoyables indique si au moins
 * un arrangeur du roster peut etre envoye sur cette mission.
 */
public record MissionListeView(
        String cible,
        String titre,
        String brief,
        boolean enCours,
        boolean terminee,
        String illustration,
        String lieu,
        double latitude,
        double longitude,
        Mission definition,
        boolean envoyables) {}
