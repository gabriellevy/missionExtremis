package com.extremis.web;

import com.extremis.core.TypeLigne;

/**
 * Ligne du journal affichee dans l'onglet mission : le texte avec son
 * type de rendu (titre de taille moyenne, phrase d'ambiance en
 * italique, ou texte ordinaire), plus eventuellement les deux faces
 * du jet de D100 (dizaines puis unites) et la reussite ou l'echec du
 * test (fond vert ou rouge dans les logs).
 */
public record LigneJournalView(
        String texte,
        TypeLigne type,
        boolean aUnJet,
        Integer deDizaines,
        Integer deUnites,
        boolean reussite) {

    public static LigneJournalView texte(String texte) {
        return new LigneJournalView(texte, TypeLigne.TEXTE, false, null, null, false);
    }

    public static LigneJournalView titre(String texte) {
        return new LigneJournalView(texte, TypeLigne.TITRE, false, null, null, false);
    }

    public static LigneJournalView ambiance(String texte) {
        return new LigneJournalView(texte, TypeLigne.AMBIANCE, false, null, null, false);
    }

    public static LigneJournalView joker(String texte) {
        return new LigneJournalView(texte, TypeLigne.JOKER, false, null, null, false);
    }

    public static LigneJournalView jet(String texte, int dizaines, int unites, boolean reussite) {
        return new LigneJournalView(texte, TypeLigne.TEXTE, true, dizaines, unites, reussite);
    }

    public boolean estTitre() {
        return type == TypeLigne.TITRE;
    }

    public boolean estAmbiance() {
        return type == TypeLigne.AMBIANCE;
    }

    public boolean estJoker() {
        return type == TypeLigne.JOKER;
    }

    /**
     * Vrai si la ligne est le resultat d'un test reussi.
     */
    public boolean estReussite() {
        return aUnJet && reussite;
    }

    /**
     * Vrai si la ligne est le resultat d'un test echoue.
     */
    public boolean estEchec() {
        return aUnJet && !reussite;
    }

    /**
     * Texte affiche : pour un titre, sans les "===" qui entourent le
     * texte brut (ils servent de marqueur, pas de decoration affichee).
     */
    public String texteAffiche() {
        if (estTitre() && texte.startsWith("=== ") && texte.endsWith(" ===")) {
            return texte.substring(4, texte.length() - 4);
        }
        return texte;
    }

    /**
     * Texte affiche en HTML : le texte brut echappe, avec les noms de
     * personnages marques "**nom**" rendus en gras.
     */
    public String texteHtml() {
        String echappe = texte
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
        return echappe.replaceAll("\\*\\*([^*]+)\\*\\*", "<b>$1</b>");
    }
}
