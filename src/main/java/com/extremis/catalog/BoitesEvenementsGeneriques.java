package com.extremis.catalog;

import java.time.Duration;
import java.util.List;

import com.extremis.core.Character;
import com.extremis.core.Competence;
import com.extremis.core.EvtMission;
import com.extremis.core.SimpleTest;
import com.extremis.core.TestAide;
import com.extremis.core.EvtMission.EffetEchec;
import com.extremis.core.EvtMission.EffetReussite;

/**
 * Boites d'evenements generiques du wiki (page "Boite evenements
 * generiques") : sequences de tests reutilisables telles quelles par
 * n'importe quelle mission, sans y etre integrees.
 *
 * Chaque boite est parametree par un prefixe (pour des ids
 * d'evenements uniques dans la mission appelante, ce qui permet
 * d'instancier plusieurs fois la meme boite) et par l'id de
 * l'evenement de la mission appelante auquel mener en cas de
 * reussite finale de la boite.
 */
public final class BoitesEvenementsGeneriques {
    private BoitesEvenementsGeneriques() {}

    /**
     * Une boite d'evenements generiques : les evenements a integrer
     * dans la mission appelante et l'id de son point d'entree.
     */
    public record Boite(List<EvtMission> evenements, String entree) {
        public Boite {
            evenements = List.copyOf(evenements);
        }
    }

    /**
     * "Marche epuisante" (wiki, page du meme nom) : test de periple
     * en boucle ; chaque echec fait perdre du temps (souffrance) et
     * rend le prochain test de periple plus facile (+20).
     */
    public static Boite marcheEpuisante(String prefixe, String evenementEnCasDeReussite) {
        String periple = prefixe + "-periple";
        String endurance = prefixe + "-endurance";
        String forceMentale = prefixe + "-force-mentale";
        return new Boite(List.of(
                EvtMission.builder(periple, "Test de périple")
                        .introduction("La marche vers le chantier à travers la forêt glaciale.")
                        .duree(Duration.ofHours(4))
                        .test(new SimpleTest(Competence.PERIPLE, 0))
                        .succes(EffetReussite.builder()
                                .texteSimple("Réussite : vous avez atteint l'objectif.")
                                .evenementSuivant(evenementEnCasDeReussite)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("Vous avez du mal à trouver le lieu et vous perdez "
                                        + "dans la forêt glaciale.")
                                .ajustementDifficulte(20)
                                .evenementAjuste(periple)
                                .evenementSuivant(endurance)
                                .build())
                        .build(),
                EvtMission.builder(endurance, "Souffrance (endurance, pour tous les personnages)")
                        .introduction("Le froid et la fatigue pèsent sur chaque arrangeur.")
                        .duree(Duration.ofHours(2))
                        .test(new SimpleTest(Competence.ENDURANCE, 0))
                        .testPourTous()
                        .succes(EffetReussite.builder()
                                .texteSimple("Les arrangeurs tiennent le coup.")
                                .evenementSuivant(forceMentale)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("Le froid vous terrasse.")
                                .degats(2)
                                .evenementSuivant(forceMentale)
                                .build())
                        .build(),
                EvtMission.builder(forceMentale, "Souffrance (force mentale, pour tous les personnages)")
                        .introduction("La peur de se perdre glace le sang de chaque arrangeur.")
                        .duree(Duration.ofHours(2))
                        .test(new SimpleTest(Competence.FORCE_MENTALE, 0))
                        .testPourTous()
                        .succes(EffetReussite.builder()
                                .texteSimple("Les arrangeurs se ressaisissent et repartent.")
                                .evenementSuivant(periple)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("La panique s'installe.")
                                .perteSangFroid(2)
                                .evenementSuivant(periple)
                                .build())
                        .build()),
                periple);
    }

    /**
     * "Travail epuisant" (wiki, page du meme nom) : test d'endurance
     * au travail, avec une perte de vitalite en cas d'echec.
     */
    public static Boite travailEpuisant(String prefixe, Duration duree, String evenementEnCasDeReussite) {
        String travail = prefixe + "-travail";
        return new Boite(List.of(
                EvtMission.builder(travail, "Travail épuisant (pour tous les personnages)")
                        .introduction("Chaque arrangeur travaille sur le chantier, dans le froid.")
                        .duree(duree)
                        .test(new SimpleTest(Competence.ENDURANCE, 0))
                        .testPourTous()
                        .succes(EffetReussite.builder()
                                .texteSimple("Travail terminé.")
                                .evenementSuivant(evenementEnCasDeReussite)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("L'épuisement vous terrasse (-2 vitalité).")
                                .texteCritique("Échec critique : l'épuisement vous terrasse "
                                        + "(-5 vitalité).")
                                .degats(2)
                                .degatsCritique(5)
                                .evenementSuivant(evenementEnCasDeReussite)
                                .build())
                        .build()),
                travail);
    }

    /**
     * "Escarmouches de bandits" (wiki, page du meme nom) : selon que
     * l'equipe possede une arme de tir ou non, échange de tir ou
     * protection du consul, puis corps a corps ; les echecs infligent
     * 3D10 vitalite a un personnage au hasard.
     */
    public static Boite escarmouchesDeBandits(String prefixe, String evenementEnCasDeReussite) {
        String attaque = prefixe + "-attaque";
        String tir = prefixe + "-tir";
        String protection = prefixe + "-protection";
        String corpsACorps = prefixe + "-corps-a-corps";
        return new Boite(List.of(
                EvtMission.builder(attaque, "Attaque de bandits")
                        .introduction("Des bandits attaquent !")
                        .duree(Duration.ofHours(1))
                        .branche("Un arrangeur possède une arme de tir : il tente d'abattre les bandits.",
                                equipe -> equipe.stream()
                                        .anyMatch(BoitesEvenementsGeneriques::aUneArmeDeTir),
                                tir)
                        .branche("Personne n'est armé d'une arme de tir : il faut protéger le consul.",
                                equipe -> true,
                                protection)
                        .build(),
                EvtMission.builder(tir, "Échange de tir")
                        .introduction("L'arrangeur armé tente d'abattre les bandits.")
                        .testeurFiltre(BoitesEvenementsGeneriques::aUneArmeDeTir)
                        .test(new SimpleTest(Competence.TIR, 0))
                        .succes(EffetReussite.builder()
                                .texteSimple("Les bandits sont fauchés par vos attaques et s'enfuient.")
                                .evenementSuivant(evenementEnCasDeReussite)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("Les tirs manquent les bandits.")
                                .evenementSuivant(corpsACorps)
                                .build())
                        .build(),
                EvtMission.builder(protection, "Protection du consul")
                        .introduction("Sans arme de tir, il faut protéger le consul des assauts.")
                        .test(new SimpleTest(Competence.PROTECTION_DU_CONSUL, 0))
                        .succes(EffetReussite.builder()
                                .texteSimple("Le consul est à l'abri.")
                                .evenementSuivant(corpsACorps)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("Les bandits passent la protection.")
                                .degatsAleatoiresMembreAuHasard(3, 10)
                                .evenementSuivant(corpsACorps)
                                .build())
                        .build(),
                EvtMission.builder(corpsACorps, "Corps à corps")
                        .introduction("Les arrangeurs affrontent les bandits au corps à corps.")
                        .test(new SimpleTest(Competence.ARMES_CORPS_A_CORPS, 0))
                        .succes(EffetReussite.builder()
                                .texteSimple("Les bandits sont fauchés par vos attaques et s'enfuient.")
                                .evenementSuivant(evenementEnCasDeReussite)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("Les bandits ont le dessus.")
                                .degatsAleatoiresMembreAuHasard(3, 10)
                                .evenementSuivant(evenementEnCasDeReussite)
                                .build())
                        .build()),
                attaque);
    }

    /**
     * "Passage à tabac" (wiki, page du même nom) : une bande d'hommes de
     * main agresse les arrangeurs pour leur infliger une correction sans
     * chercher à les tuer. Les arrangeurs tentent d'abord de réagir puis
     * de fuir ; ceux qui échouent doivent se battre, et une bagarre
     * perdue mène à l'événement de défaite de la mission appelante.
     */
    public static Boite passageATabac(String prefixe, String evenementEnCasDeReussite,
                                      String evenementEnCasDeDefaite) {
        String reflexes = prefixe + "-reflexes";
        String mouvement = prefixe + "-mouvement";
        String bagarre = prefixe + "-bagarre";
        return new Boite(List.of(
                EvtMission.builder(reflexes, "Passage à tabac")
                        .introduction("Une bande d’hommes de main agresse les arrangeurs pour leur infliger "
                                + "une bonne correction, sans avoir l’intention de les tuer.")
                        .duree(Duration.ofMinutes(10))
                        .test(new SimpleTest(Competence.REFLEXES, 0))
                        .succes(EffetReussite.builder()
                                .texteSimple("Les arrangeurs réagissent rapidement et tentent de fuir.")
                                .evenementSuivant(mouvement)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("Les arrangeurs sont surpris et n’ont d’autre choix que de "
                                        + "se battre.")
                                .evenementSuivant(bagarre)
                                .build())
                        .build(),
                EvtMission.builder(mouvement, "Tentative de fuite")
                        .introduction("Chaque arrangeur tente de fuir pour échapper aux hommes de main.")
                        .duree(Duration.ofMinutes(10))
                        .test(new SimpleTest(Competence.MOUVEMENT, 0))
                        .testPourTous()
                        .succes(EffetReussite.builder()
                                .texteSimple("L’arrangeur a réussi à s’enfuir indemne.")
                                .evenementSuivant(evenementEnCasDeReussite)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("L’arrangeur est coincé et doit se battre.")
                                .evenementSuivant(bagarre)
                                .build())
                        .build(),
                EvtMission.builder(bagarre, "Bagarre contre les hommes de main")
                        .introduction("Les arrangeurs qui n’ont pas pu fuir affrontent les hommes de main "
                                + "pendant que les autres couvrent leur fuite. L’affrontement éprouve "
                                + "les nerfs (-1 sang-froid avant le test).")
                        .duree(Duration.ofMinutes(15))
                        .coutSangFroidTesteur(1)
                        .test(new TestAide(Competence.BAGARRE, -30))
                        .succes(EffetReussite.builder()
                                .texteSimple("Les arrangeurs parviennent à résister et à repousser les "
                                        + "assaillants. Ils en sortent un peu éprouvés.")
                                .texteSuperieur("Les arrangeurs écrasent complètement les sbires, qui "
                                        + "repartent la queue entre les jambes.")
                                .evenementSuivant(evenementEnCasDeReussite)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("Les arrangeurs se sont fait salement tabasser : le "
                                        + "combattant perd 1D10 de vitalité.")
                                .texteSuperieur("Les arrangeurs se sont fait salement tabasser : le "
                                        + "combattant perd 2D10 de vitalité.")
                                .degatsAleatoires(1, 10)
                                .degatsAleatoiresSuperieur(2, 10)
                                .evenementSuivant(evenementEnCasDeDefaite)
                                .evenementSuivantSuperieur(evenementEnCasDeDefaite)
                                .build())
                        .build()),
                reflexes);
    }

    public static Boite combatContreUnCuadrilla(String prefixe, String evenementEnCasDeReussite) {
        return combatContreUnCuadrilla(prefixe, Duration.ofHours(1), evenementEnCasDeReussite);
    }

    public static Boite combatContreUnCuadrilla(String prefixe, Duration duree,
                                                String evenementEnCasDeReussite) {
        String attaque = prefixe + "-attaque";
        String tir = prefixe + "-tir";
        String chance = prefixe + "-chance";
        String corpsACorps = prefixe + "-corps-a-corps";
        String bilan = prefixe + "-bilan";
        String compteur = prefixe + "-conquistadors";
        return new Boite(List.of(
                EvtMission.builder(attaque, "Combat contre un cuadrilla")
                        .introduction("Une cuadrilla de conquistadors attaque les arrangeurs.")
                        .duree(duree)
                        .initialiserCompteurAleatoire(compteur, 1, 10,
                                "La cuadrilla compte [nombre] conquistadors.")
                        .branche("Un arrangeur possède une arme de tir.",
                                equipe -> equipe.stream().anyMatch(BoitesEvenementsGeneriques::aUneArmeDeTir),
                                tir)
                        .branche("Aucun arrangeur ne possède d’arme de tir.",
                                equipe -> true,
                                chance)
                        .build(),
                EvtMission.builder(tir, "Échange de tir")
                        .introduction("Les arrangeurs armés tentent d’abattre des conquistadors.")
                        .testeurFiltre(BoitesEvenementsGeneriques::aUneArmeDeTir)
                        .test(new TestAide(Competence.TIR, 0))
                        .succes(EffetReussite.builder()
                                .texteSimple("Un conquistador est abattu.")
                                .texteSuperieur("1D6 : [jet] → [nombre] conquistadors sont abattus. "
                                        + "Il reste [restant] conquistadors.")
                                .retraitCompteur(compteur, 1)
                                .retraitCompteurAleatoireSuperieur(compteur, 1, 6)
                                .evenementSuivant(bilan)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("Les tirs manquent leurs cibles et la cuadrilla riposte.")
                                .evenementSuivant(chance)
                                .build())
                        .build(),
                EvtMission.builder(chance, "Sous les tirs de la cuadrilla")
                        .introduction("Chaque arrangeur tente d’échapper aux tirs.")
                        .test(new SimpleTest(Competence.CHANCE, 0))
                        .testPourTous()
                        .succes(EffetReussite.builder()
                                .texteSimple("L’arrangeur échappe aux tirs.")
                                .evenementSuivant(corpsACorps)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("L’arrangeur est touché : il subit 2D10 de vitalité.")
                                .texteSuperieur("L’arrangeur est grièvement touché : il subit 4D10 de vitalité.")
                                .degatsAleatoires(2, 10)
                                .degatsAleatoiresSuperieur(4, 10)
                                .evenementSuivant(corpsACorps)
                                .build())
                        .build(),
                EvtMission.builder(corpsACorps, "Corps à corps")
                        .introduction("Les arrangeurs affrontent les conquistadors au corps à corps.")
                        .duree(Duration.ofMinutes(15))
                        .test(new TestAide(Competence.ARMES_CORPS_A_CORPS, 0))
                        .succes(EffetReussite.builder()
                                .texteSimple("Un conquistador est abattu.")
                                .texteSuperieur("1D6 : [jet] → [nombre] conquistadors sont abattus. "
                                        + "Il reste [restant] conquistadors.")
                                .retraitCompteur(compteur, 1)
                                .retraitCompteurAleatoireSuperieur(compteur, 1, 6)
                                .evenementSuivant(bilan)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("L’arrangeur est blessé : il subit 2D10 de vitalité.")
                                .texteSuperieur("L’arrangeur est grièvement blessé : il subit 4D10 de vitalité.")
                                .degatsAleatoires(2, 10)
                                .degatsAleatoiresSuperieur(4, 10)
                                .evenementSuivant(corpsACorps)
                                .build())
                        .build(),
                EvtMission.builder(bilan, "Bilan du combat")
                        .brancheEtat("Des conquistadors sont toujours debout.",
                                (equipe, etat) -> etat.compteur(compteur) > 0,
                                corpsACorps)
                        .brancheEtat("La cuadrilla est vaincue.",
                                (equipe, etat) -> true,
                                evenementEnCasDeReussite)
                        .build()),
                attaque);
    }

    /**
     * "Combat à mains nues un contre un" (wiki, page du même nom) : un
     * duel sportif entre l'arrangeur et un adversaire, sans aucune
     * intervention extérieure. L'adversaire a 14 points de vitalité,
     * suivis par un compteur, et la base de compétence BCEnnemi donnée
     * pour toutes ses caractéristiques (bagarre, force...) : la
     * difficulté des tests de l'arrangeur est le MODO de Brigandyne
     * (wiki, page "Les tests Brigandyne") : 50 - compétence adverse.
     * Chaque passe d'armes dure dix minutes et est un test de bagarre.
     * Les dégâts sont ceux de Brigandyne (wiki, page "Combats dans
     * Brigandyne") : frapper à mains nues cause (FOR - 3) + RU du
     * test, minimum 1, et un RU de 0 pour le vainqueur est un coup
     * critique (10 points puis relances explosives du dé des unités) ;
     * le journal affiche le calcul et la vitalité restante du blessé.
     * L'adversaire ne fait aucun test : c'est toujours l'arrangeur qui
     * teste, et les coups de l'adversaire utilisent sa FOR de
     * Brigandyne (BCEnnemi / 10), sans coup critique. Une réussite avec
     * marge donne l'occasion d'envoyer l'adversaire au tapis (test de
     * force), un échec avec marge met l'arrangeur au tapis (test de
     * force pour se relever) : le combat s'arrête dès qu'un combattant
     * tombe à 0 de vitalité ou ne parvient pas à se relever. Comme le
     * combat est à mains nues, le vaincu ne risque pas de mourir mais
     * à la fin du combat chacun des deux combattants regagne son
     * endurance en vitalité.
     */
    public static Boite combatAMainsNuesUnContreUn(String prefixe, int baseCompetenceAdversaire,
                                                  String evenementEnCasDeVictoire,
                                                  String evenementEnCasDeDefaite) {
        int modo = 50 - baseCompetenceAdversaire;
        int forceAdversaire = baseCompetenceAdversaire / 10;
        String debut = prefixe + "-debut";
        String bagarre = prefixe + "-bagarre";
        String bilan = prefixe + "-bilan";
        String vitaliteAdversaire = prefixe + "-vitalite-adversaire";
        String forceAttaque = prefixe + "-force-attaque";
        String forceDefense = prefixe + "-force-defense";
        return new Boite(List.of(
                EvtMission.builder(debut, "Début du combat à mains nues")
                        .introduction("L’arrangeur et son adversaire entrent sur l’aire de "
                                + "combat pour s’affronter à mains nues, sans aucune "
                                + "intervention extérieure.")
                        .initialiserCompteur(vitaliteAdversaire, 14,
                                "L’adversaire de l’arrangeur a 14 de vitalité (base de compétence "
                                        + baseCompetenceAdversaire + ", MODO "
                                        + (modo >= 0 ? "+" : "") + modo + ").")
                        .succes(EffetReussite.builder()
                                .evenementSuivant(bagarre)
                                .build())
                        .build(),
                EvtMission.builder(bagarre, "Combat à mains nues un contre un")
                        .introduction("L’arrangeur et son adversaire échangent les coups.")
                        .duree(Duration.ofMinutes(10))
                        .test(new SimpleTest(Competence.BAGARRE, modo))
                        .succes(EffetReussite.builder()
                                .texteSimple("L’arrangeur remporte la passe d’armes et inflige "
                                        + "[nombre] de dégâts à son adversaire. Il lui reste [restant] "
                                        + "de vitalité.")
                                .texteSuperieur("L’arrangeur remporte la passe d’armes avec brio et "
                                        + "inflige [nombre] de dégâts à son adversaire. Il lui reste "
                                        + "[restant] de vitalité et il vacille.")
                                .degatsMainsNuesSurCompteur(vitaliteAdversaire)
                                .evenementSuivant(bilan)
                                .evenementSuivantSuperieur(forceAttaque)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("L’adversaire remporte la passe d’armes : l’arrangeur "
                                        + "subit les dégâts standards.")
                                .texteSuperieur("L’adversaire remporte la passe d’armes avec brio : "
                                        + "l’arrangeur encaisse un coup terrible et vacille.")
                                .degatsMainsNues(forceAdversaire)
                                .evenementSuivant(bagarre)
                                .evenementSuivantSuperieur(forceDefense)
                                .build())
                        .build(),
                EvtMission.builder(forceAttaque, "Adversaire au tapis")
                        .introduction("L’adversaire vacille : l’arrangeur tente de l’envoyer au "
                                + "tapis.")
                        .test(new SimpleTest(Competence.FORCE, modo))
                        .succes(EffetReussite.builder()
                                .texteSimple("L’adversaire de l’arrangeur ne parvient pas à se "
                                        + "relever. L’arrangeur a vaincu.")
                                .evenementSuivant(evenementEnCasDeVictoire)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("L’adversaire se relève et le combat continue.")
                                .evenementSuivant(bilan)
                                .build())
                        .build(),
                EvtMission.builder(forceDefense, "Arrangeur au tapis")
                        .introduction("L’arrangeur vacille après un coup terrible : il tente de "
                                + "se relever.")
                        .test(new SimpleTest(Competence.FORCE, modo))
                        .succes(EffetReussite.builder()
                                .texteSimple("L’arrangeur se relève et le combat continue.")
                                .evenementSuivant(bagarre)
                                .build())
                        .echec(EffetEchec.builder()
                                .texteSimple("L’arrangeur ne parvient pas à se relever. Il est "
                                        + "vaincu.")
                                .evenementSuivant(evenementEnCasDeDefaite)
                                .build())
                        .build(),
                EvtMission.builder(bilan, "Bilan du round")
                        .brancheEtat("L’adversaire n’a plus de vitalité : il ne parvient pas à "
                                + "se relever. L’arrangeur a vaincu.",
                                (equipe, etat) -> etat.compteur(vitaliteAdversaire) <= 0,
                                evenementEnCasDeVictoire)
                        .brancheEtat("L’adversaire est toujours debout : le combat continue.",
                                (equipe, etat) -> true,
                                bagarre)
                        .build()),
                debut);
    }

    /**
     * Un personnage possede une arme à feu (fusil, fusil à pompe,
     * carabine, pistolet, revolver, arquebuse, mousquet...) dans
     * son inventaire : le fusil à pompe silencieux de Chigur et le
     * pistolet de Pavel Kortchagine comptent tous deux comme armes
     * à feu.
     */
    public static boolean aUneArmeDeTir(Character personnage) {
        return personnage.inventory().stream().anyMatch(item -> {
            String i = item.toLowerCase();
            return i.contains("fusil") || i.contains("carabine") || i.contains("pistolet")
                    || i.contains("revolver") || i.contains("arquebuse") || i.contains("mousquet")
                    || i.contains("arme de tir") || i.contains("arme à feu");
        });
    }
}
