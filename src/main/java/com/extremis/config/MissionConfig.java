package com.extremis.config;

import com.extremis.catalog.Missions;
import com.extremis.core.Mission;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("!test-rapide")
public class MissionConfig {

    @Bean
    public Mission rumeursDePossessionDemoniaque() {
        return Missions.rumeursDePossessionDemoniaque();
    }

    @Bean
    public Mission constructionDeCheminDeFer() {
        return Missions.constructionDeCheminDeFer();
    }

    @Bean
    public Mission pasUnPaysPourLesVieux() {
        return Missions.pasUnPaysPourLesVieux();
    }

    @Bean
    public Mission congresKomsomolHouleux() {
        return Missions.congresKomsomolHouleux();
    }

    @Bean
    public Mission dysfonctionnementAuMoratorium() {
        return Missions.dysfonctionnementAuMoratorium();
    }

    @Bean
    public Mission rechercheDeChampignonsTonsegs() {
        return Missions.rechercheDeChampignonsTonsegs();
    }

    @Bean
    public Mission candidatDangereuxAuComiteCentralDesJacobins() {
        return Missions.candidatDangereuxAuComiteCentralDesJacobins();
    }

    @Bean
    public Mission rechercheDeLArchePerdue() {
        return Missions.rechercheDeLArchePerdue();
    }

    @Bean
    public Mission grandTournoiDArtsMartiaux() {
        return Missions.grandTournoiDArtsMartiaux();
    }
}
