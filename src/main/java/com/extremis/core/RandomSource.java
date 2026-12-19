package com.extremis.core;

public interface RandomSource {
    int roll();

    default int de(int faces) {
        if (faces <= 0) {
            throw new IllegalArgumentException("Le nombre de faces doit être positif.");
        }
        return Math.floorMod(roll() - 1, faces) + 1;
    }

    /**
     * Lance un D100 et renvoie le resultat sous forme de deux des a
     * dix faces (dizaines + unites) pour un affichage graphique.
     */
    default JetDes jetD100() {
        return JetDes.d100(roll());
    }
}
