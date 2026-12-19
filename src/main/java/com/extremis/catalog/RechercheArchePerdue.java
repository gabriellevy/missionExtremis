package com.extremis.catalog;

import com.extremis.catalog.BoitesEvenementsGeneriques.Boite;
import com.extremis.core.Competence;
import com.extremis.core.EvtMission;
import com.extremis.core.EvtMission.EffetEchec;
import com.extremis.core.EvtMission.EffetReussite;
import com.extremis.core.Lieu;
import com.extremis.core.Mission;
import com.extremis.core.SimpleTest;
import com.extremis.core.TestAideMaitriseDuTesteur;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class RechercheArchePerdue {
    private static final String ARCHEOLOGIE = "Archéologie";

    private RechercheArchePerdue() {}

    static Mission normale() {
        return creer(Durees.normales());
    }

    static Mission rapide() {
        return creer(Durees.rapides());
    }

    private record Durees(Duration rechercheInitiale, Duration nouvelleRecherche, Duration course,
                          Duration perceptionSansMedaillon, Duration volSansMedaillon, Duration voyage,
                          Duration retard, Duration perceptionAvecMedaillon, Duration volApresRetard,
                          Duration combat) {
        static Durees normales() {
            return new Durees(Duration.ofHours(18), Duration.ofHours(10), Duration.ofHours(12),
                    Duration.ofHours(5), Duration.ofHours(3), Duration.ofHours(12), Duration.ofHours(10),
                    Duration.ofHours(5), Duration.ofHours(5), Duration.ofHours(1));
        }

        static Durees rapides() {
            return new Durees(Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofSeconds(1),
                    Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofSeconds(1),
                    Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofSeconds(1),
                    Duration.ofSeconds(1));
        }
    }

    private static Mission creer(Durees d) {
        Boite combatMedaillon = BoitesEvenementsGeneriques.combatContreUnCuadrilla(
                "arche-combat-medaillon", d.combat(), "medaillon-repris");
        Boite combatArche = BoitesEvenementsGeneriques.combatContreUnCuadrilla(
                "arche-combat-arche", d.combat(), "arche-reprise");

        List<EvtMission> evenements = new ArrayList<>();
        evenements.add(rechercheDuMedaillon("recherche-initiale-du-medaillon",
                d.rechercheInitiale(), combatMedaillon));
        evenements.add(rechercheDuMedaillon("nouvelle-recherche-du-medaillon",
                d.nouvelleRecherche(), combatMedaillon));
        evenements.add(EvtMission.builder("medaillon-trouve-en-premier", "Le médaillon trouvé en premier")
                .introduction("Les arrangeurs localisent rapidement le médaillon.")
                .effet("Les arrangeurs peuvent gagner Tanis avant les conquistadors.")
                .succes(EffetReussite.builder()
                        .evenementSuivant("voyage-a-tanis")
                        .build())
                .build());
        evenements.addAll(combatMedaillon.evenements());
        evenements.add(EvtMission.builder("medaillon-repris", "Le médaillon repris")
                .introduction("Les arrangeurs battent les conquistadors et s’emparent du médaillon.")
                .effet("Le médaillon est en leur possession pour gagner Tanis.")
                .succes(EffetReussite.builder()
                        .evenementSuivant("voyage-a-tanis")
                        .build())
                .build());
        evenements.add(EvtMission.builder("course-contre-les-conquistadors", "La course contre les conquistadors")
                .introduction("Les conquistadors ont trouvé le médaillon en premiers. "
                        + "Il faut atteindre la cité de Tanis où se trouve l’arche avant eux.")
                .duree(d.course())
                .test(new SimpleTest(Competence.PERIPLE, -10))
                .succes(EffetReussite.builder()
                        .texteSimple("Les arrangeurs arrivent avant les conquistadors, mais sans le médaillon.")
                        .evenementSuivant("recherche-de-l-arche-sans-medaillon")
                        .build())
                .echec(EffetEchec.builder()
                        .texteSimple("Les arrangeurs arrivent trop tard : les conquistadors sont déjà partis avec l’arche.")
                        .evenementSuivant("defaite")
                        .build())
                .build());
        evenements.add(perceptionDeLArche("recherche-de-l-arche-sans-medaillon",
                d.perceptionSansMedaillon(), -30,
                "Grâce à leur sens de l’observation, les arrangeurs trouvent la salle secrète où se trouve l’arche.",
                "victoire", "vol-de-l-arche-sans-medaillon"));
        evenements.add(EvtMission.builder("vol-de-l-arche-sans-medaillon", "Voler l’arche sans être repéré")
                .introduction("Les conquistadors arrivent en force et trouvent l’arche. "
                        + "Chaque arrangeur tente de voler le camion de l’arche.")
                .duree(d.volSansMedaillon())
                .test(new SimpleTest(Competence.DISCRETION, -10))
                .testPourTous()
                .reussiteSiAuMoinsUnSucces()
                .succes(EffetReussite.builder()
                        .texteSimple("L’arrangeur réussit à voler le camion de l’arche et à l’emporter.")
                        .evenementSuivant("victoire")
                        .build())
                .echec(EffetEchec.builder()
                        .texteSimple("L’arrangeur est capturé par les conquistadors.")
                        .exclureJoueurSystematiquement()
                        .evenementSuivant("defaite")
                        .build())
                .build());
        evenements.add(EvtMission.builder("voyage-a-tanis", "Voyage à Tanis")
                .introduction("Les arrangeurs gagnent Tanis avec le médaillon pour s’emparer de l’arche.")
                .duree(d.voyage())
                .test(new SimpleTest(Competence.PERIPLE, 0))
                .succes(EffetReussite.builder()
                        .texteSimple("Les arrangeurs arrivent à Tanis avant les conquistadors avec le médaillon.")
                        .evenementSuivant("recherche-de-l-arche-avec-medaillon")
                        .build())
                .echec(EffetEchec.builder()
                        .texteSimple("Les arrangeurs sont retardés dans leur traversée de la Méditerranée.")
                        .evenementSuivant("retard-dans-la-traversee")
                        .build())
                .build());
        evenements.add(perceptionDeLArche("recherche-de-l-arche-avec-medaillon",
                d.perceptionAvecMedaillon(), 0,
                "Le médaillon aide les arrangeurs à repérer la chambre de l’arche.",
                "victoire", "vol-de-l-arche-sans-medaillon"));
        evenements.add(EvtMission.builder("retard-dans-la-traversee", "Retard dans la traversée")
                .introduction("À leur arrivée, les conquistadors tiennent la zone. "
                        + "Il faudra leur prendre l’arche sous le nez discrètement.")
                .duree(d.retard())
                .effet("Les arrangeurs s’infiltrent parmi les ouvriers.")
                .succes(EffetReussite.builder()
                        .evenementSuivant("recherche-de-l-arche-apres-retard")
                        .build())
                .build());
        evenements.add(perceptionDeLArche("recherche-de-l-arche-apres-retard",
                d.perceptionAvecMedaillon(), 0,
                "Infiltrés parmi les ouvriers, les arrangeurs repèrent la chambre de l’arche.",
                "vol-de-l-arche-apres-retard", "vol-de-l-arche-sans-medaillon"));
        evenements.add(EvtMission.builder("vol-de-l-arche-apres-retard", "Prendre l’arche discrètement")
                .introduction("Les arrangeurs tentent de prendre l’arche sans être repérés.")
                .duree(d.volApresRetard())
                .test(new SimpleTest(Competence.DISCRETION, 0))
                .succes(EffetReussite.builder()
                        .texteSimple("Les arrangeurs dérobent l’arche sans être repérés.")
                        .evenementSuivant("victoire")
                        .build())
                .echec(EffetEchec.builder()
                        .texteSimple("Les arrangeurs sont repérés par une cuadrilla de garde. Il faut les vaincre très vite.")
                        .evenementSuivant(combatArche.entree())
                        .build())
                .build());
        evenements.addAll(combatArche.evenements());
        evenements.add(EvtMission.builder("arche-reprise", "L’arche reprise")
                .introduction("Les arrangeurs battent les conquistadors et s’emparent de l’arche.")
                .effet("L’arche est à nouveau en sûreté avec les arrangeurs.")
                .succes(EffetReussite.builder()
                        .evenementSuivant("victoire")
                        .build())
                .build());
        evenements.add(EvtMission.builder("victoire", "Victoire")
                .introduction("L’arche perdue a été retrouvée.")
                .effet("Les arrangeurs ont emporté l’arche et l’ont cachée "
                        + "dans la grande cave des reliques sous le Louvre.")
                .succes(EffetReussite.builder()
                        .evenementSuivant(null)
                        .build())
                .build());
        evenements.add(EvtMission.builder("defaite", "Défaite")
                .introduction("Les conquistadors ont emporté l’arche.")
                .effet("Les conquistadors ont emporté l’arche : la mission est un échec.")
                .build());

        return new Mission(
                "recherche-arche-perdue",
                "À la recherche de l’arche perdue",
                "Des conquistadors recherchent une grande relique chrétienne perdue : "
                        + "l’arche d’alliance des Israëlites. Les cathares et les templiers la revendiquent "
                        + "et les zaporogues s’y intéressent aussi. Il faut la trouver avant les conquistadors, "
                        + "l’emporter et la cacher dans la grande cave des reliques sous le Louvre. "
                        + "Mission interdite aux personnages chrétiens et aux membres des coteries "
                        + "conquistadors, cathares et templiers.",
                Lieu.TANIS,
                List.of(Competence.RAGOT, Competence.PERIPLE, Competence.PERCEPTION,
                        Competence.DISCRETION, Competence.CHANCE, Competence.TIR,
                        Competence.ARMES_CORPS_A_CORPS),
                evenements,
                Set.of("conquistadors", "cathares", "templiers"));
    }

    private static EvtMission rechercheDuMedaillon(String id, Duration duree, Boite combat) {
        return EvtMission.builder(id, "Recherche du médaillon")
                .introduction("Il faut déjà trouver le médaillon qui indique où se trouve l’arche.")
                .duree(duree)
                .test(new TestAideMaitriseDuTesteur(Competence.RAGOT, -30, ARCHEOLOGIE, 20))
                .succes(EffetReussite.builder()
                        .texteSimple("Les arrangeurs découvrent où est le médaillon, mais des conquistadors "
                                + "venus pour la même chose les attendent sur place.")
                        .texteSuperieur("Les arrangeurs localisent rapidement le médaillon.")
                        .evenementSuivant(combat.entree())
                        .evenementSuivantSuperieur("medaillon-trouve-en-premier")
                        .build())
                .echec(EffetEchec.builder()
                        .texteSimple("Les arrangeurs ont beaucoup de mal à trouver le médaillon.")
                        .texteSuperieur("Les conquistadors ont trouvé le médaillon en premiers.")
                        .evenementSuivant("nouvelle-recherche-du-medaillon")
                        .evenementSuivantSuperieur("course-contre-les-conquistadors")
                        .build())
                .build();
    }

    private static EvtMission perceptionDeLArche(String id, Duration duree, int difficulte,
                                                 String texteReussite, String evenementEnCasDeReussite,
                                                 String evenementEnCasDEchec) {
        return EvtMission.builder(id, "Recherche de la salle de l’arche")
                .introduction("Les arrangeurs cherchent la salle secrète où se trouve l’arche.")
                .duree(duree)
                .test(new TestAideMaitriseDuTesteur(Competence.PERCEPTION, difficulte, ARCHEOLOGIE, 20))
                .succes(EffetReussite.builder()
                        .texteSimple(texteReussite)
                        .evenementSuivant(evenementEnCasDeReussite)
                        .build())
                .echec(EffetEchec.builder()
                        .texteSimple("Les arrangeurs ne parviennent pas à prendre l’arche sans être repérés.")
                        .evenementSuivant(evenementEnCasDEchec)
                        .build())
                .build();
    }
}
