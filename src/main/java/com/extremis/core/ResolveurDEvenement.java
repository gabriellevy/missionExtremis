package com.extremis.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.extremis.core.EvtMission.EffetEchec;
import com.extremis.core.EvtMission.EffetReussite;
import com.extremis.core.EvtMission.InitialisationCompteur;
import com.extremis.core.EvtMission.RetraitCompteur;

/**
 * Moteur de resolution des evenements de mission (wiki, page
 * "Missions") : le PJ avec la plus haute valeur de la competence
 * concernee tente le test D100, et la reussite ou l'echec (critique
 * ou non) declenche l'effet correspondant et designe l'evenement
 * suivant.
 */
public final class ResolveurDEvenement {
    private final RandomSource random;

    public ResolveurDEvenement(RandomSource random) {
        this.random = random;
    }

    public RandomSource sourceAleatoire() {
        return random;
    }

    /**
     * Etat mutable porte par la resolution : exclusions,
     * ajustements de difficulte par evenement, essais de boucles.
     */
    public static final class EtatMission {
        private final Map<String, Integer> ajustements = new LinkedHashMap<>();
        private final Map<String, Integer> compteurs = new LinkedHashMap<>();

        public int ajustement(String evenementId) {
            return ajustements.getOrDefault(evenementId, 0);
        }

        public void appliquerAjustement(String evenementId, int valeur) {
            ajustements.merge(evenementId, valeur, Integer::sum);
        }

        public void restaurerAjustements(Map<String, Integer> valeurs) {
            ajustements.clear();
            if (valeurs != null) {
                ajustements.putAll(valeurs);
            }
        }

        public Map<String, Integer> snapshotAjustements() {
            return new LinkedHashMap<>(ajustements);
        }

        public int compteur(String nom) {
            return compteurs.getOrDefault(nom, 0);
        }

        public void definirCompteur(String nom, int valeur) {
            compteurs.put(nom, valeur);
        }

        public void retirerCompteur(String nom, int valeur) {
            compteurs.put(nom, Math.max(0, compteur(nom) - valeur));
        }

        public void restaurerCompteurs(Map<String, Integer> valeurs) {
            compteurs.clear();
            if (valeurs != null) {
                compteurs.putAll(valeurs);
            }
        }

        public Map<String, Integer> snapshotCompteurs() {
            return new LinkedHashMap<>(compteurs);
        }
    }

    /**
     * Resultat de la resolution d'un evenement.
     *
     * @param evenementSuivant id de l'evenement suivant, null si la mission est terminee
     * @param victoire         true si l'evenement declare la victoire de la mission
     */
    public record ResultatEvenement(String evenementSuivant, boolean victoire,
                                    ResultatTest resultatTest, String testeurId) {
        public ResultatEvenement(String evenementSuivant, boolean victoire) {
            this(evenementSuivant, victoire, null, null);
        }
    }

    private record RetraitCompteurEffectue(int jet, int nombre, int restant) {}

    public ResultatEvenement resoudre(EvtMission evenement, List<Character> equipe,
                                      EtatMission etat, Consumer<LigneJournal> journal) {
        return resoudreInterne(evenement, equipe, etat, journal, null);
    }

    public ResultatEvenement resoudreAvecReussiteForcee(EvtMission evenement, List<Character> equipe,
                                                        EtatMission etat, Consumer<LigneJournal> journal) {
        return resoudreInterne(evenement, equipe, etat, journal, ResultatTest.REUSSITE);
    }

    private ResultatEvenement resoudreInterne(EvtMission evenement, List<Character> equipe,
                                              EtatMission etat, Consumer<LigneJournal> journal,
                                              ResultatTest reussiteForcee) {
        Optional<SkillTest> testOpt = evenement.test();
        if (testOpt.isEmpty()) {
            evenement.initialisationCompteur().ifPresent(initialisation ->
                    initialiserCompteur(initialisation, etat, journal));
            if (evenement.effet() != null) {
                journal.accept(new LigneJournal(evenement.effet()));
            }
            appliquerEffetsEquipe(evenement, equipe, journal);
            Optional<String> branche = premiereBrancheRemplie(evenement, equipe, etat, journal);
            if (branche.isPresent()) {
                return new ResultatEvenement(branche.get(), false);
            }
            return new ResultatEvenement(evenement.succes().map(EffetReussite::evenementSuivant).orElse(null),
                    evenement.succes().isPresent() && evenement.succes().get().evenementSuivant() == null
                            && evenement.effet() != null);
        }
        SkillTest test = testOpt.get();
        int ajustement = etat.ajustement(evenement.id());
        SkillTest testAjuste = ajustement == 0 ? test
                : new TestAjuste(test, ajustement);
        if (evenement.testPourTous()) {
            return resoudreTestPourTous(evenement, testAjuste, equipe, etat, journal, reussiteForcee);
        }
        Predicate<Character> filtre = evenement.testeurFiltre().orElse(c -> true);
        Optional<Character> candidat = testAjuste.bestCandidate(equipe.stream()
                .filter(filtre).toList());
        if (candidat.isEmpty()) {
            journal.accept(new LigneJournal("Aucun membre de l'equipe n'est en état de tenter le test de "
                    + test.skill().label() + "."));
            return new ResultatEvenement(evenement.echec().map(EffetEchec::evenementSuivant).orElse(null), false);
        }
        Character joueur = candidat.get();
        JetDes jet = null;
        ResultatTest resultat;
        if (reussiteForcee != null) {
            resultat = reussiteForcee;
        } else {
            jet = random.jetD100();
            resultat = ResultatTest.duJet(testAjuste.target(joueur, equipe), jet.valeur());
        }
        evenement.coutSangFroidTesteur().ifPresent(cout -> {
            joueur.perteSangFroid(cout);
            journal.accept(new LigneJournal(joueur.name() + " perd " + cout
                    + " de sang-froid avant le test (restant : " + joueur.sangFroid() + ")."));
        });
        if (jet != null) {
            journal.accept(new LigneJournal(joueur.name() + " tente le test de " + test.skill().label()
                    + " (cible " + testAjuste.target(joueur, equipe) + " sur D100) et obtient un " + jet.valeur()
                    + " : " + libelle(resultat) + ".", jet, resultat.estReussite()));
        } else {
            journal.accept(new LigneJournal(joueur.name() + " tente le test de " + test.skill().label()
                    + " (cible " + testAjuste.target(joueur, equipe) + " sur D100) : " + libelle(resultat)
                    + " (coïncidence calculée)."));
        }
        if (resultat.estReussite()) {
            ResultatEvenement r = appliquerReussite(evenement, resultat, joueur, jet, etat, journal);
            return new ResultatEvenement(r.evenementSuivant(), r.victoire(), resultat, joueur.id());
        }
        ResultatEvenement r = appliquerEchec(evenement, resultat, joueur, jet, equipe, etat, journal);
        return new ResultatEvenement(r.evenementSuivant(), r.victoire(), resultat, joueur.id());
    }

    private static String libelle(ResultatTest resultat) {
        return switch (resultat) {
            case REUSSITE_CRITIQUE -> "une réussite critique";
            case REUSSITE_MAJEURE -> "une réussite majeure";
            case REUSSITE -> "une réussite";
            case ECHEC -> "un échec";
            case ECHEC_MAJEUR -> "un échec majeur";
            case ECHEC_CRITIQUE -> "un échec critique";
        };
    }

    /**
     * Applique les effets portant sur toute l'equipe (wiki, page
     * "Missions") : pertes de sang-froid ou degats collectifs.
     */
    private void appliquerEffetsEquipe(EvtMission evenement, List<Character> equipe,
                                       Consumer<LigneJournal> journal) {
        evenement.perteSangFroidEquipe().ifPresent(perte -> {
            for (Character membre : equipe) {
                if (membre.isActif()) {
                    membre.perteSangFroid(perte);
                    journal.accept(new LigneJournal(membre.name() + " perd " + perte
                            + " de sang-froid (restant : " + membre.sangFroid() + ")."));
                }
            }
        });
        evenement.degatsEquipe().ifPresent(degats -> {
            for (Character membre : equipe) {
                if (membre.isActif()) {
                    membre.applyDamage(degats);
                    journal.accept(new LigneJournal(membre.name() + " subit " + degats
                            + " degats (vitalite restante : " + membre.vitalite() + ")."));
                    if (!membre.isAlive()) {
                        journal.accept(new LigneJournal(membre.name() + " succombe."));
                    }
                }
            }
        });
    }

    private Optional<String> premiereBrancheRemplie(EvtMission evenement, List<Character> equipe,
                                                    EtatMission etat,
                                                    Consumer<LigneJournal> journal) {
        for (EvtMission.Branche branche : evenement.branches()) {
            List<Character> actifs = equipe.stream().filter(Character::isActif).toList();
            if (branche.condition().test(actifs)) {
                if (branche.texte() != null) {
                    journal.accept(new LigneJournal(branche.texte()));
                }
                return Optional.of(branche.evenementSuivant());
            }
        }
        for (EvtMission.BrancheEtat branche : evenement.branchesEtat()) {
            List<Character> actifs = equipe.stream().filter(Character::isActif).toList();
            if (branche.condition().test(actifs, etat)) {
                if (branche.texte() != null) {
                    journal.accept(new LigneJournal(branche.texte()));
                }
                return Optional.of(branche.evenementSuivant());
            }
        }
        return Optional.empty();
    }

    private void initialiserCompteur(InitialisationCompteur initialisation, EtatMission etat,
                                     Consumer<LigneJournal> journal) {
        int valeur = initialisation.des() != null
                ? lancerDes(initialisation.des()) : initialisation.valeurFixe();
        etat.definirCompteur(initialisation.nom(), valeur);
        if (initialisation.texte() != null) {
            journal.accept(new LigneJournal(initialisation.texte()
                    .replace("[nombre]", Integer.toString(valeur))));
        }
    }

    private RetraitCompteurEffectue appliquerRetraitCompteur(RetraitCompteur retrait, EtatMission etat) {
        if (retrait == null) {
            return null;
        }
        int jet = retrait.desAleatoires() == null ? 0 : lancerDes(retrait.desAleatoires());
        int disponible = etat.compteur(retrait.nom());
        int nombre = Math.min(disponible, retrait.valeurFixe() + jet);
        etat.retirerCompteur(retrait.nom(), nombre);
        return new RetraitCompteurEffectue(jet, nombre, etat.compteur(retrait.nom()));
    }

    /**
     * Caracteristique FOR de Brigandyne d'un personnage (wiki, page
     * "Combats dans Brigandyne") : sa valeur de Force en pourcentage
     * divisee par 10.
     */
    private static int forceBrigandyne(Character personnage) {
        return personnage.skillValue(Competence.FORCE) / 10;
    }

    /**
     * Degats a mains nues de Brigandyne : (FOR - 3) + RU du test,
     * minimum 1 ; un RU de 0 pour le vainqueur est un coup critique
     * (10 points, puis relances explosives du de des unites tant
     * qu'un 0 sort).
     */
    private int degatsMainsNues(int force, int ru) {
        if (ru == 0) {
            int total = 10;
            int unite;
            do {
                unite = random.de(10) % 10;
                total += unite;
            } while (unite == 0);
            return total;
        }
        return Math.max(1, force - 3 + ru);
    }

    /**
     * Resultat des unites du test : celui du jet, ou un de des unites
     * tire au hasard quand la reussite est forcee (coincidence
     * calculee).
     */
    private int resultatDesUnites(JetDes jet) {
        return jet != null ? jet.unites() : random.de(10) % 10;
    }

    private ResultatEvenement appliquerReussite(EvtMission evenement, ResultatTest resultat,
                                                Character joueur, JetDes jet, EtatMission etat,
                                                Consumer<LigneJournal> journal) {
        EffetReussite succes = evenement.succes().orElse(null);
        String suivant = null;
        if (succes != null) {
            RetraitCompteur retrait = resultat.estReussiteSuperieure()
                    && succes.retraitCompteurSuperieur() != null
                    ? succes.retraitCompteurSuperieur() : succes.retraitCompteur();
            RetraitCompteurEffectue retraitEffectue = appliquerRetraitCompteur(retrait, etat);
            if (succes.degatsMainsNues() != null) {
                int ru = resultatDesUnites(jet);
                int force = forceBrigandyne(joueur);
                int degats = degatsMainsNues(force, ru);
                String nom = succes.degatsMainsNues().nomCompteur();
                int disponible = etat.compteur(nom);
                int nombre = Math.min(disponible, degats);
                etat.retirerCompteur(nom, nombre);
                retraitEffectue = new RetraitCompteurEffectue(ru, nombre, etat.compteur(nom));
                if (ru == 0) {
                    journal.accept(new LigneJournal("Coup critique (RU 0) : 10 points puis "
                            + "relances du dé des unités = " + degats + " de dégâts."));
                } else {
                    journal.accept(new LigneJournal("Dégâts à mains nues : (FOR " + force
                            + " - 3) + RU " + ru + " = " + degats + "."));
                }
            }
            String texte = resultat.estReussiteSuperieure() && succes.texteSuperieur() != null
                    ? succes.texteSuperieur()
                    : resultat == ResultatTest.REUSSITE_CRITIQUE && succes.texteCritique() != null
                    ? succes.texteCritique() : succes.texteSimple();
            if (texte != null) {
                String texteJournal = texte.replace("\\[nom du perso\\]", joueur.name());
                if (retraitEffectue != null) {
                    texteJournal = texteJournal
                            .replace("[jet]", Integer.toString(retraitEffectue.jet()))
                            .replace("[nombre]", Integer.toString(retraitEffectue.nombre()))
                            .replace("[restant]", Integer.toString(retraitEffectue.restant()));
                }
                journal.accept(new LigneJournal(texteJournal));
            }
            if (succes.recompense() != null) {
                joueur.addItem(succes.recompense());
                journal.accept(new LigneJournal(joueur.name() + " obtient : " + succes.recompense()));
            }
            if (succes.ajustementDifficulte() != null) {
                List<String> cibles = succes.evenementsAjustes().isEmpty()
                        ? List.of(evenement.id()) : succes.evenementsAjustes();
                for (String cible : cibles) {
                    etat.appliquerAjustement(cible, succes.ajustementDifficulte());
                    journal.accept(new LigneJournal("La difficulté du test de l'événement " + cible
                            + " sera baissée de " + Math.abs(succes.ajustementDifficulte()) + "."));
                }
            }
            suivant = resultat.estReussiteSuperieure() && succes.evenementSuivantSuperieur() != null
                    ? succes.evenementSuivantSuperieur() : succes.evenementSuivant();
        } else if (evenement.effet() != null) {
            journal.accept(new LigneJournal(evenement.effet()));
        }
        return new ResultatEvenement(suivant, suivant == null && succes != null);
    }

    /**
     * Test "pour tous" (wiki, boites generiques) : chaque personnage
     * actif tente le test individuellement, avec ses propres effets de
     * reussite ou d'echec. L'evenement suivant est celui de l'echec si
     * au moins un personnage a echoue, celui de la reussite sinon.
     */
    private ResultatEvenement resoudreTestPourTous(EvtMission evenement, SkillTest test,
                                                   List<Character> equipe, EtatMission etat,
                                                   Consumer<LigneJournal> journal,
                                                   ResultatTest reussiteForcee) {
        Predicate<Character> filtre = evenement.testeurFiltre().orElse(c -> true);
        List<Character> testeurs = equipe.stream().filter(Character::isActif).filter(filtre).toList();
        if (testeurs.isEmpty()) {
            journal.accept(new LigneJournal("Aucun membre de l'equipe n'est en état de tenter le test de "
                    + test.skill().label() + "."));
            return new ResultatEvenement(evenement.echec().map(EffetEchec::evenementSuivant).orElse(null), false);
        }
        boolean auMoinsUnEchec = false;
        boolean auMoinsUnSucces = false;
        String premierTesteurEnEchec = null;
        for (Character joueur : testeurs) {
            JetDes jet = null;
            ResultatTest resultat;
            if (reussiteForcee != null) {
                resultat = reussiteForcee;
            } else {
                jet = random.jetD100();
                resultat = ResultatTest.duJet(test.target(joueur, equipe), jet.valeur());
            }
            evenement.coutSangFroidTesteur().ifPresent(cout -> {
                joueur.perteSangFroid(cout);
                journal.accept(new LigneJournal(joueur.name() + " perd " + cout
                        + " de sang-froid avant le test (restant : " + joueur.sangFroid() + ")."));
            });
            if (jet != null) {
                journal.accept(new LigneJournal(joueur.name() + " tente le test de " + test.skill().label()
                        + " (cible " + test.target(joueur, equipe) + " sur D100) et obtient un " + jet.valeur()
                        + " : " + libelle(resultat) + ".", jet, resultat.estReussite()));
            } else {
                journal.accept(new LigneJournal(joueur.name() + " tente le test de " + test.skill().label()
                        + " (cible " + test.target(joueur, equipe) + " sur D100) : " + libelle(resultat)
                        + " (coïncidence calculée)."));
            }
            if (resultat.estReussite()) {
                auMoinsUnSucces = true;
                appliquerReussite(evenement, resultat, joueur, jet, etat, journal);
            } else {
                auMoinsUnEchec = true;
                if (premierTesteurEnEchec == null) {
                    premierTesteurEnEchec = joueur.id();
                }
                appliquerEchecIndividuel(evenement, resultat, joueur, jet, equipe, journal);
            }
        }
        EffetEchec echec = evenement.echec().orElse(null);
        EffetReussite succes = evenement.succes().orElse(null);
        if (auMoinsUnEchec && echec != null && echec.ajustementDifficulte() != null) {
            String cible = echec.evenementAjuste() != null ? echec.evenementAjuste() : evenement.id();
            etat.appliquerAjustement(cible, echec.ajustementDifficulte());
            journal.accept(new LigneJournal("La difficulté du test de l'événement " + cible
                    + " sera baissée de " + Math.abs(echec.ajustementDifficulte()) + "."));
        }
        String suivant;
        if (evenement.reussiteSiAuMoinsUnSucces()) {
            boolean reussiteGlobale = auMoinsUnSucces;
            suivant = reussiteGlobale
                    ? (succes == null ? null : succes.evenementSuivant())
                    : (echec == null ? null : echec.evenementSuivant());
            return new ResultatEvenement(suivant, false,
                    reussiteGlobale ? ResultatTest.REUSSITE : ResultatTest.ECHEC,
                    reussiteGlobale ? null : premierTesteurEnEchec);
        }
        if (auMoinsUnEchec && echec != null && echec.evenementSuivant() != null) {
            suivant = echec.evenementSuivant();
        } else if (succes != null) {
            suivant = succes.evenementSuivant();
        } else {
            suivant = null;
        }
        return new ResultatEvenement(suivant, false,
                auMoinsUnEchec ? ResultatTest.ECHEC : ResultatTest.REUSSITE, premierTesteurEnEchec);
    }

    private ResultatEvenement appliquerEchec(EvtMission evenement, ResultatTest resultat,
                                             Character joueur, JetDes jet, List<Character> equipe,
                                             EtatMission etat,
                                             Consumer<LigneJournal> journal) {
        EffetEchec echec = evenement.echec().orElse(null);
        String suivant = null;
        if (echec != null) {
            appliquerEchecIndividuel(evenement, resultat, joueur, jet, equipe, journal);
            if (echec.ajustementDifficulte() != null) {
                String cible = echec.evenementAjuste() != null ? echec.evenementAjuste() : evenement.id();
                etat.appliquerAjustement(cible, echec.ajustementDifficulte());
                journal.accept(new LigneJournal("La difficulté du test de l'événement " + cible
                        + " sera baissée de " + Math.abs(echec.ajustementDifficulte()) + "."));
            }
            suivant = resultat.estEchecSuperieur() && echec.evenementSuivantSuperieur() != null
                    ? echec.evenementSuivantSuperieur()
                    : resultat == ResultatTest.ECHEC_CRITIQUE && echec.evenementSuivantCritique() != null
                    ? echec.evenementSuivantCritique() : echec.evenementSuivant();
        }
        return new ResultatEvenement(suivant, false);
    }

    private void appliquerEchecIndividuel(EvtMission evenement, ResultatTest resultat,
                                          Character joueur, JetDes jet, List<Character> equipe,
                                          Consumer<LigneJournal> journal) {
        EffetEchec echec = evenement.echec().orElse(null);
        if (echec == null) {
            return;
        }
        String texte = resultat.estEchecSuperieur() && echec.texteSuperieur() != null
                ? echec.texteSuperieur()
                : resultat == ResultatTest.ECHEC_CRITIQUE && echec.texteCritique() != null
                ? echec.texteCritique() : echec.texteSimple();
        if (texte == null && evenement.effet() != null) {
            texte = evenement.effet();
        }
        if (texte != null) {
            journal.accept(new LigneJournal(texte.replace("\\[nom du perso\\]", joueur.name())));
        }
        if ((resultat == ResultatTest.ECHEC_CRITIQUE && echec.exclureJoueur())
                || echec.exclureJoueurSystematiquement()) {
            joueur.exclure();
            journal.accept(new LigneJournal(joueur.name() + " est exclu de l'aventure."));
        }
        int degatsSubis = resultat == ResultatTest.ECHEC_CRITIQUE && echec.degatsCritique() != null
                ? echec.degatsCritique() : (echec.degats() != null ? echec.degats() : 0);
        if (degatsSubis > 0) {
            joueur.applyDamage(degatsSubis);
            journal.accept(new LigneJournal(joueur.name() + " subit " + degatsSubis
                    + " degats (vitalite restante : " + joueur.vitalite() + ")."));
            if (!joueur.isAlive()) {
                journal.accept(new LigneJournal(joueur.name() + " succombe."));
            }
        }
        EvtMission.DesDegats des = null;
        if (resultat.estEchecSuperieur() && echec.degatsAleatoiresSuperieur() != null) {
            des = echec.degatsAleatoiresSuperieur();
        } else if (resultat == ResultatTest.ECHEC_CRITIQUE && echec.degatsAleatoiresCritique() != null) {
            des = echec.degatsAleatoiresCritique();
        } else if (echec.degatsAleatoires() != null) {
            des = echec.degatsAleatoires();
        }
        if (des != null) {
            int total = lancerDes(des);
            joueur.applyDamage(total);
            journal.accept(new LigneJournal(joueur.name() + " subit " + des.nombreDeDes()
                    + "D" + des.faces() + " degats (" + total + ", vitalite restante : "
                    + joueur.vitalite() + ")."));
            if (!joueur.isAlive()) {
                journal.accept(new LigneJournal(joueur.name() + " succombe."));
            }
        }
        if (echec.degatsAleatoiresMembreAuHasard() != null) {
            List<Character> actifs = equipe.stream().filter(Character::isActif).toList();
            if (!actifs.isEmpty()) {
                Character victime = actifs.get(Math.floorMod(random.roll(), actifs.size()));
                int total = lancerDes(echec.degatsAleatoiresMembreAuHasard());
                victime.applyDamage(total);
                journal.accept(new LigneJournal(victime.name() + " subit "
                        + echec.degatsAleatoiresMembreAuHasard().nombreDeDes() + "D"
                        + echec.degatsAleatoiresMembreAuHasard().faces()
                        + " degats (" + total + ", vitalite restante : " + victime.vitalite() + ")."));
                if (!victime.isAlive()) {
                    journal.accept(new LigneJournal(victime.name() + " succombe."));
                }
            }
        }
        if (echec.degatsMainsNues() != null) {
            int ru = resultatDesUnites(jet);
            int force = echec.degatsMainsNues().forceAttaquant();
            int degats = Math.max(1, force - 3 + ru);
            journal.accept(new LigneJournal("Dégâts à mains nues : (FOR " + force
                    + " - 3) + RU " + ru + " = " + degats + "."));
            joueur.applyDamage(degats);
            journal.accept(new LigneJournal(joueur.name() + " subit " + degats
                    + " degats (vitalite restante : " + joueur.vitalite() + ")."));
            if (!joueur.isAlive()) {
                journal.accept(new LigneJournal(joueur.name() + " succombe."));
            }
        }
        if (echec.perteSangFroid() != null && echec.perteSangFroid() > 0) {
            joueur.perteSangFroid(echec.perteSangFroid());
            journal.accept(new LigneJournal(joueur.name() + " perd " + echec.perteSangFroid()
                    + " de sang-froid (restant : " + joueur.sangFroid() + ")."));
        }
    }

    private int lancerDes(EvtMission.DesDegats des) {
        int total = 0;
        for (int i = 0; i < des.nombreDeDes(); i++) {
            total += random.de(des.faces());
        }
        return total;
    }

    /**
     * Test D100 avec un ajustement de difficulte supplementaire
     * (par exemple la difficulté baissée de 10 apres un échec).
     */
    private record TestAjuste(SkillTest test, int ajustement) implements SkillTest {
        @Override
        public Competence skill() {
            return test.skill();
        }

        @Override
        public int difficulty() {
            return test.difficulty() + ajustement;
        }

        @Override
        public int target(Character character, List<Character> equipe) {
            return test.target(character, equipe) + ajustement;
        }
    }
}
