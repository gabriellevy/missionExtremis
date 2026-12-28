package com.extremis.core;

/**
 * Une ligne du journal de mission : un texte, un type pour le rendu
 * formate (titre, ambiance, texte ordinaire), et eventuellement le
 * jet de des qui l'a produite (affiche sous forme d'images de des
 * dans les logs) ainsi que la reussite ou l'echec du test
 * correspondant (pour le fond colore du journal).
 */
public record LigneJournal(String texte, JetDes jet, TypeLigne type, Boolean reussite) {

    public LigneJournal(String texte) {
        this(texte, null, TypeLigne.TEXTE, null);
    }

    public LigneJournal(String texte, JetDes jet) {
        this(texte, jet, TypeLigne.TEXTE, null);
    }

    public LigneJournal(String texte, JetDes jet, TypeLigne type) {
        this(texte, jet, type, null);
    }

    public LigneJournal(String texte, JetDes jet, boolean reussite) {
        this(texte, jet, TypeLigne.TEXTE, reussite);
    }

    public static LigneJournal titre(String texte) {
        return new LigneJournal(texte, null, TypeLigne.TITRE, null);
    }

    public static LigneJournal ambiance(String texte) {
        return new LigneJournal(texte, null, TypeLigne.AMBIANCE, null);
    }

    public static LigneJournal joker(String texte) {
        return new LigneJournal(texte, null, TypeLigne.JOKER, null);
    }

    public boolean aUnJet() {
        return jet != null;
    }

    /**
     * Reussite du test qui a produit cette ligne : la valeur stockee
     * si elle existe (jets recents, persistes en base), sinon devinee
     * depuis le texte ("... : une reussite ..." ou "... : un echec
     * ...") pour les lignes enregistrees avant l'ajout du champ.
     */
    public boolean reussiteEffective() {
        if (reussite != null) {
            return reussite;
        }
        return devinerReussite(texte);
    }

    /**
     * Devine la reussite ou l'echec depuis le texte de la ligne.
     */
    public static boolean devinerReussite(String texte) {
        return texte != null && texte.contains("réussite") && !texte.contains("échec");
    }
}
