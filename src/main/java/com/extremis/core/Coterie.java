package com.extremis.core;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Liste de toutes les coteries du wiki (page "Effet jdr des
 * coteries"). Les missions interdisent des coteries a leurs equipes
 * via cet enum ; la conversion depuis et vers les libelles utilises
 * en base (chaine libre, accents et pluriel compris) se fait par
 * depuisLibelle et libelle.
 */
public enum Coterie {
    ACHERON("Achéron", "Achéronais"),
    BASTETS("Bastets"),
    CATHARES("Cathares", "Cathare"),
    CONQUISTADORS("Conquistadors"),
    CULTE_DU_PLAISIR("Culte du plaisir"),
    DANAOS("Danaos"),
    ECLESIA("Écclésia"),
    ELFES("Elfes"),
    ESTHETES("Esthètes", "Esthète", "esthete"),
    FEERIQUES("Féériques", "Fériques", "Férique"),
    JACOBINS("Jacobins", "Jacobin", "jacobin"),
    KEISSANITES("Keissanites"),
    KHAOS("Khaos"),
    LOTUS_BLANC("Lotus blanc"),
    LUMIERES("Lumières"),
    OGRES("Ogres"),
    ORKS("Orks"),
    PERFORMEURS("Performeurs"),
    SAABIS("Saabis", "Saabi"),
    SCHWEIZERS("Schweizers", "Schweizer"),
    SKAVENS("Skavens"),
    TEMPLIERS("Templiers", "Templier"),
    TRANSHUMANISTES("Transhumanistes", "Transhumaniste"),
    TYRANIDES("Tyranides"),
    TZIGANES("Tziganes"),
    ZAPOROGUES("Zaporogues", "Zaporogue");

    private final String libelle;
    private final Set<String> variantes;

    Coterie(String libelle, String... variantes) {
        this.libelle = libelle;
        this.variantes = Set.of(variantes);
    }

    /**
     * Libelle affichable de la coterie, tel qu'il apparait dans le
     * wiki ; c'est la seule conversion en chaine de caracteres.
     */
    public String libelle() {
        return libelle;
    }

    /**
     * Renvoie la coterie correspondant a un libelle libre : la
     * comparaison ignore la casse, les accents et le pluriel
     * (exemples : "Cathare", "templiers", "Saabi", "Fériques").
     * Renvoie null si le libelle ne designe aucune coterie connue
     * (notamment "aucune" ou une coterie non repertoriee).
     */
    public static Coterie depuisLibelle(String libelle) {
        if (libelle == null || libelle.isBlank()) {
            return null;
        }
        return PAR_LIBELLE_NORMALISE.get(normaliser(libelle));
    }

    private static String normaliser(String texte) {
        String normalise = Normalizer.normalize(texte.trim().toLowerCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        if (normalise.endsWith("s")) {
            normalise = normalise.substring(0, normalise.length() - 1);
        }
        return normalise;
    }

    private static final Map<String, Coterie> PAR_LIBELLE_NORMALISE = construireIndex();

    private static Map<String, Coterie> construireIndex() {
        Map<String, Coterie> index = new LinkedHashMap<>();
        for (Coterie coterie : values()) {
            List<String> libelles = new java.util.ArrayList<>();
            libelles.add(coterie.libelle);
            libelles.addAll(coterie.variantes);
            for (String libelle : libelles) {
                index.putIfAbsent(normaliser(libelle), coterie);
            }
        }
        return Map.copyOf(index);
    }
}
