package com.extremis.core;

/**
 * Niveaux de résultat d'un test D100 selon les règles Brigandyne du wiki.
 */
public enum ResultatTest {
    REUSSITE_CRITIQUE(true, true),
    REUSSITE_MAJEURE(true, true),
    REUSSITE(true, false),
    ECHEC(false, false),
    ECHEC_MAJEUR(false, true),
    ECHEC_CRITIQUE(false, true);

    private static final int CIBLE_MIN_REUSSITE_MAJEURE = 20;
    private static final int CIBLE_EXEMPTION_ECHEC_MAJEUR = 80;

    private final boolean reussite;
    private final boolean superieur;

    ResultatTest(boolean reussite, boolean superieur) {
        this.reussite = reussite;
        this.superieur = superieur;
    }

    public boolean estReussite() {
        return reussite;
    }

    public boolean estReussiteSuperieure() {
        return reussite && superieur;
    }

    public boolean estEchecSuperieur() {
        return !reussite && superieur;
    }

    public static ResultatTest duJet(int cible, int de) {
        if (de <= cible) {
            if (de % 10 == 0) {
                return REUSSITE_CRITIQUE;
            }
            if (de <= 9 && cible >= CIBLE_MIN_REUSSITE_MAJEURE) {
                return REUSSITE_MAJEURE;
            }
            return REUSSITE;
        }
        if (de % 10 == 0) {
            return ECHEC_CRITIQUE;
        }
        if (de >= 91 && de <= 99 && cible < CIBLE_EXEMPTION_ECHEC_MAJEUR) {
            return ECHEC_MAJEUR;
        }
        return ECHEC;
    }
}
