package com.extremis.core;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * Un evenement de mission (wiki, page "Missions") : une succession
 * d'evenements dont les reussites ou echecs menent a d'autres evenements.
 *  ------------
 * Chaque evenement a une duree avant d'etre realise. Au debut son texte
 * d'introduction s'affiche, et seulement une fois la duree ecoulee son
 * effet s'affiche, y compris les resultats des tests de caracteristiques.
 */
public final class EvtMission {
    private final String id;
    private final String titre;
    private final String introduction;
    private final String effet;
    private final Duration duree;
    private final SkillTest test;
    private final boolean testPourTous;
    private final EffetReussite succes;
    private final EffetEchec echec;
    private final Integer perteSangFroidEquipe;
    private final Integer degatsEquipe;
    private final Integer coutSangFroidTesteur;
    private final Predicate<Character> testeurFiltre;
    private final List<Branche> branches;
    private final List<BrancheEtat> branchesEtat;
    private final boolean reussiteSiAuMoinsUnSucces;
    private final InitialisationCompteur initialisationCompteur;

    /**
     * Degats aleatoires expreses en des (par exemple 2D10 de vitalite).
     */
    public record DesDegats(int nombreDeDes, int faces) {}

    /**
     * Degats a mains nues selon les regles de Brigandyne (wiki, page
     * "Combats dans Brigandyne") : (FOR - 3) + RU du test, minimum 1 ;
     * un RU de 0 pour le vainqueur est un coup critique (10 points,
     * puis relances explosives du de des unites). Pour une reussite,
     * les degats sont retires du compteur nomCompteur (la vitalite de
     * l'adversaire) avec la force du testeur ; pour un echec, ils sont
     * subis par le testeur avec la force forceAttaquant de
     * l'adversaire, sans coup critique car celui-ci ne fait aucun
     * test.
     */
    public record DegatsMainsNues(String nomCompteur, Integer forceAttaquant) {}

    public record InitialisationCompteur(String nom, int valeurFixe, DesDegats des, String texte) {}

    public record RetraitCompteur(String nom, int valeurFixe, DesDegats desAleatoires) {}

    /**
     * Un evenement de branchement (wiki, page "Missions") : selon la
     * composition de l'equipe, la premiere branche dont la condition
     * est remplie designe l'evenement suivant.
     */
    public record Branche(String texte, Predicate<List<Character>> condition, String evenementSuivant) {}

    /**
     * Un evenement de branchement dependant de l'etat de la mission
     * (wiki, page "Missions") : la premiere branche dont la condition,
     * qui peut lire les ajustements de difficulte accumules, designe
     * l'evenement suivant. Les branches d'etat sont evaluees apres les
     * branches simples : un evenement qui melange les deux ne doit donc
     * pas avoir de branche simple toujours vraie, qui court-circuiterait
     * ses branches d'etat.
     */
    public record BrancheEtat(String texte,
                              BiPredicate<List<Character>, ResolveurDEvenement.EtatMission> condition,
                              String evenementSuivant) {}

    public record EffetReussite(
            String texteCritique,
            String texteSimple,
            String recompense,
            Integer ajustementDifficulte,
            List<String> evenementsAjustes,
            String evenementSuivant,
            String texteSuperieur,
            String evenementSuivantSuperieur,
            RetraitCompteur retraitCompteur,
            RetraitCompteur retraitCompteurSuperieur,
            DegatsMainsNues degatsMainsNues) {

        public EffetReussite(String texteCritique, String texteSimple, String recompense,
                             String evenementSuivant) {
            this(texteCritique, texteSimple, recompense, null, List.of(), evenementSuivant,
                    null, null, null, null, null);
        }

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {
            private String texteCritique;
            private String texteSimple;
            private String recompense;
            private Integer ajustementDifficulte;
            private List<String> evenementsAjustes = new ArrayList<>();
            private String evenementSuivant;
            private String texteSuperieur;
            private String evenementSuivantSuperieur;
            private RetraitCompteur retraitCompteur;
            private RetraitCompteur retraitCompteurSuperieur;
            private DegatsMainsNues degatsMainsNues;

            public Builder texteCritique(String texte) {
                this.texteCritique = texte;
                return this;
            }

            public Builder texteSimple(String texte) {
                this.texteSimple = texte;
                return this;
            }

            public Builder texteSuperieur(String texte) {
                this.texteSuperieur = texte;
                return this;
            }

            public Builder recompense(String recompense) {
                this.recompense = recompense;
                return this;
            }

            /**
             * Ajuste la difficulté d'autres événements (par exemple un
             * +20 aux tests suivants) ; sans evenementsAjustes,
             * l'événement courant est la cible.
             */
            public Builder ajustementDifficulte(int ajustement, String... evenementsAjustes) {
                this.ajustementDifficulte = ajustement;
                this.evenementsAjustes = List.of(evenementsAjustes);
                return this;
            }

            public Builder evenementSuivant(String id) {
                this.evenementSuivant = id;
                return this;
            }

            public Builder evenementSuivantSuperieur(String id) {
                this.evenementSuivantSuperieur = id;
                return this;
            }

            public Builder retraitCompteur(String nom, int valeur) {
                this.retraitCompteur = new RetraitCompteur(nom, valeur, null);
                return this;
            }

            public Builder retraitCompteurAleatoire(String nom, int nombreDeDes, int faces) {
                this.retraitCompteur = new RetraitCompteur(nom, 0,
                        new DesDegats(nombreDeDes, faces));
                return this;
            }

            public Builder retraitCompteurAleatoireSuperieur(String nom, int nombreDeDes, int faces) {
                this.retraitCompteurSuperieur = new RetraitCompteur(nom, 0,
                        new DesDegats(nombreDeDes, faces));
                return this;
            }

            /**
             * Degats a mains nues de Brigandyne ((FOR - 3) + RU) infliges
             * a l'adversaire en retirant nomCompteur, sa vitalite, avec
             * la force du testeur.
             */
            public Builder degatsMainsNuesSurCompteur(String nomCompteur) {
                this.degatsMainsNues = new DegatsMainsNues(nomCompteur, null);
                return this;
            }

            public EffetReussite build() {
                return new EffetReussite(texteCritique, texteSimple, recompense,
                        ajustementDifficulte, List.copyOf(evenementsAjustes), evenementSuivant,
                        texteSuperieur, evenementSuivantSuperieur, retraitCompteur,
                        retraitCompteurSuperieur, degatsMainsNues);
            }
        }
    }

    public record EffetEchec(
            String texteSimple,
            String texteCritique,
            Integer degats,
            Integer degatsCritique,
            DesDegats degatsAleatoires,
            DesDegats degatsAleatoiresCritique,
            DesDegats degatsAleatoiresMembreAuHasard,
            Integer perteSangFroid,
            boolean exclureJoueur,
            Integer ajustementDifficulte,
            String evenementAjuste,
            String evenementSuivant,
            String evenementSuivantCritique,
            String texteSuperieur,
            DesDegats degatsAleatoiresSuperieur,
            String evenementSuivantSuperieur,
            boolean exclureJoueurSystematiquement,
            DegatsMainsNues degatsMainsNues) {

        public static Builder builder() {
            return new Builder();
        }

        public static final class Builder {
            private String texteSimple;
            private String texteCritique;
            private Integer degats;
            private Integer degatsCritique;
            private DesDegats degatsAleatoires;
            private DesDegats degatsAleatoiresCritique;
            private DesDegats degatsAleatoiresMembreAuHasard;
            private Integer perteSangFroid;
            private boolean exclureJoueur;
            private Integer ajustementDifficulte;
            private String evenementAjuste;
            private String evenementSuivant;
            private String evenementSuivantCritique;
            private String texteSuperieur;
            private DesDegats degatsAleatoiresSuperieur;
            private String evenementSuivantSuperieur;
            private boolean exclureJoueurSystematiquement;
            private DegatsMainsNues degatsMainsNues;

            public Builder texteSimple(String texte) {
                this.texteSimple = texte;
                return this;
            }

            public Builder texteCritique(String texte) {
                this.texteCritique = texte;
                return this;
            }

            public Builder texteSuperieur(String texte) {
                this.texteSuperieur = texte;
                return this;
            }

            public Builder degats(int degats) {
                this.degats = degats;
                return this;
            }

            public Builder degatsCritique(int degats) {
                this.degatsCritique = degats;
                return this;
            }

            public Builder degatsAleatoires(int nombreDeDes, int faces) {
                this.degatsAleatoires = new DesDegats(nombreDeDes, faces);
                return this;
            }

            public Builder degatsAleatoiresCritique(int nombreDeDes, int faces) {
                this.degatsAleatoiresCritique = new DesDegats(nombreDeDes, faces);
                return this;
            }

            public Builder degatsAleatoiresSuperieur(int nombreDeDes, int faces) {
                this.degatsAleatoiresSuperieur = new DesDegats(nombreDeDes, faces);
                return this;
            }

            public Builder degatsAleatoiresMembreAuHasard(int nombreDeDes, int faces) {
                this.degatsAleatoiresMembreAuHasard = new DesDegats(nombreDeDes, faces);
                return this;
            }

            public Builder perteSangFroid(int perte) {
                this.perteSangFroid = perte;
                return this;
            }

            public Builder exclureJoueur() {
                this.exclureJoueur = true;
                return this;
            }

            public Builder exclureJoueurSystematiquement() {
                this.exclureJoueurSystematiquement = true;
                return this;
            }

            public Builder ajustementDifficulte(int ajustement) {
                this.ajustementDifficulte = ajustement;
                return this;
            }

            public Builder evenementSuivant(String id) {
                this.evenementSuivant = id;
                return this;
            }

            /**
             * Evenement suivant specifique a l'echec critique (par
             * exemple un "E+" vers une boite d'evenements generiques) ;
             * sans cet appel, l'echec critique suit le meme chemin
             * que l'echec simple.
             */
            public Builder evenementSuivantCritique(String id) {
                this.evenementSuivantCritique = id;
                return this;
            }

            public Builder evenementSuivantSuperieur(String id) {
                this.evenementSuivantSuperieur = id;
                return this;
            }

            public Builder evenementAjuste(String id) {
                this.evenementAjuste = id;
                return this;
            }

            /**
             * Degats a mains nues de Brigandyne ((FOR - 3) + RU) subis
             * par le testeur, avec la force de l'adversaire donnee
             * (un adversaire sans test n'obtient pas de coup critique).
             */
            public Builder degatsMainsNues(int forceAttaquant) {
                this.degatsMainsNues = new DegatsMainsNues(null, forceAttaquant);
                return this;
            }

            public EffetEchec build() {
                return new EffetEchec(texteSimple, texteCritique, degats, degatsCritique, degatsAleatoires,
                        degatsAleatoiresCritique, degatsAleatoiresMembreAuHasard, perteSangFroid, exclureJoueur,
                        ajustementDifficulte, evenementAjuste, evenementSuivant, evenementSuivantCritique,
                        texteSuperieur, degatsAleatoiresSuperieur, evenementSuivantSuperieur,
                        exclureJoueurSystematiquement, degatsMainsNues);
            }
        }
    }

    private EvtMission(Builder builder) {
        this.id = builder.id;
        this.titre = builder.titre;
        this.introduction = builder.introduction;
        this.effet = builder.effet;
        this.duree = builder.duree;
        this.test = builder.test;
        this.testPourTous = builder.testPourTous;
        this.succes = builder.succes;
        this.echec = builder.echec;
        this.perteSangFroidEquipe = builder.perteSangFroidEquipe;
        this.degatsEquipe = builder.degatsEquipe;
        this.coutSangFroidTesteur = builder.coutSangFroidTesteur;
        this.testeurFiltre = builder.testeurFiltre;
        this.branches = List.copyOf(builder.branches);
        this.branchesEtat = List.copyOf(builder.branchesEtat);
        this.reussiteSiAuMoinsUnSucces = builder.reussiteSiAuMoinsUnSucces;
        this.initialisationCompteur = builder.initialisationCompteur;
    }

    public String id() { return id; }
    public String titre() { return titre; }
    public String introduction() { return introduction; }
    public String effet() { return effet; }
    public Duration duree() { return duree; }
    public Optional<SkillTest> test() { return Optional.ofNullable(test); }

    /**
     * Quand un test est "pour tous" (wiki, boites generiques) : chaque
     * personnage actif de l'equipe tente le test individuellement,
     * avec ses propres reussite/echec et effets, au lieu qu'un seul
     * personnage (le meilleur) ne tente le test.
     */
    public boolean testPourTous() { return testPourTous; }
    public Optional<EffetReussite> succes() { return Optional.ofNullable(succes); }
    public Optional<EffetEchec> echec() { return Optional.ofNullable(echec); }
    public Optional<Integer> perteSangFroidEquipe() { return Optional.ofNullable(perteSangFroidEquipe); }
    public Optional<Integer> degatsEquipe() { return Optional.ofNullable(degatsEquipe); }
    public Optional<Integer> coutSangFroidTesteur() { return Optional.ofNullable(coutSangFroidTesteur); }
    public Optional<Predicate<Character>> testeurFiltre() { return Optional.ofNullable(testeurFiltre); }
    public List<Branche> branches() { return branches; }
    public List<BrancheEtat> branchesEtat() { return branchesEtat; }
    public boolean reussiteSiAuMoinsUnSucces() { return reussiteSiAuMoinsUnSucces; }
    public Optional<InitialisationCompteur> initialisationCompteur() {
        return Optional.ofNullable(initialisationCompteur);
    }

    public static Builder builder(String id, String titre) {
        return new Builder(id, titre);
    }

    public static final class Builder {
        private final String id;
        private final String titre;
        private String introduction;
        private String effet;
        private Duration duree = Duration.ZERO;
        private SkillTest test;
        private boolean testPourTous;
        private EffetReussite succes;
        private EffetEchec echec;
        private Integer perteSangFroidEquipe;
        private Integer degatsEquipe;
        private Integer coutSangFroidTesteur;
        private Predicate<Character> testeurFiltre;
        private List<Branche> branches = new ArrayList<>();
        private List<BrancheEtat> branchesEtat = new ArrayList<>();
        private boolean reussiteSiAuMoinsUnSucces;
        private InitialisationCompteur initialisationCompteur;

        private Builder(String id, String titre) {
            this.id = id;
            this.titre = titre;
        }

        public Builder introduction(String introduction) {
            this.introduction = introduction;
            return this;
        }

        public Builder effet(String effet) {
            this.effet = effet;
            return this;
        }

        public Builder duree(Duration duree) {
            this.duree = duree;
            return this;
        }

        public Builder test(SkillTest test) {
            this.test = test;
            return this;
        }

        public Builder testPourTous() {
            this.testPourTous = true;
            return this;
        }

        public Builder reussiteSiAuMoinsUnSucces() {
            this.reussiteSiAuMoinsUnSucces = true;
            return this;
        }

        public Builder initialiserCompteurAleatoire(String nom, int nombreDeDes, int faces, String texte) {
            this.initialisationCompteur = new InitialisationCompteur(nom, 0,
                    new DesDegats(nombreDeDes, faces), texte);
            return this;
        }

        /**
         * Initialise un compteur a une valeur fixe (par exemple la
         * vitalite d'un adversaire), avec un texte de journal ou null.
         */
        public Builder initialiserCompteur(String nom, int valeur, String texte) {
            this.initialisationCompteur = new InitialisationCompteur(nom, valeur, null, texte);
            return this;
        }

        public Builder succes(EffetReussite succes) {
            this.succes = succes;
            return this;
        }

        public Builder echec(EffetEchec echec) {
            this.echec = echec;
            return this;
        }

        public Builder perteSangFroidEquipe(int perte) {
            this.perteSangFroidEquipe = perte;
            return this;
        }

        public Builder degatsEquipe(int degats) {
            this.degatsEquipe = degats;
            return this;
        }

        public Builder coutSangFroidTesteur(int cout) {
            this.coutSangFroidTesteur = cout;
            return this;
        }

        public Builder testeurFiltre(Predicate<Character> filtre) {
            this.testeurFiltre = filtre;
            return this;
        }

        public Builder branche(String texte, Predicate<List<Character>> condition, String evenementSuivant) {
            this.branches.add(new Branche(texte, condition, evenementSuivant));
            return this;
        }

        public Builder brancheEtat(String texte,
                                   BiPredicate<List<Character>, ResolveurDEvenement.EtatMission> condition,
                                   String evenementSuivant) {
            this.branchesEtat.add(new BrancheEtat(texte, condition, evenementSuivant));
            return this;
        }

        public EvtMission build() {
            return new EvtMission(this);
        }
    }
}
