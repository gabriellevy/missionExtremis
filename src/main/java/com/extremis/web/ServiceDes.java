package com.extremis.web;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Genere l'image d'un de a dix faces (D10, style jeu de role) sous
 * forme de data URI SVG : un polygone a dix faces vu de dessus,
 * portant son chiffre comme sur un vrai D10 en acrylique. Le de des
 * unites affiche "0" a "9" ; le de des dizaines affiche "00" a "90",
 * comme un vrai de de dizaines de D100. Un jet de D100 est affiche
 * par deux des (dizaines puis unites).
 */
@Component
public class ServiceDes {

    private static final int TAILLE = 64;
    private static final double RAYON = 28.0;
    private static final double CX = TAILLE / 2.0;
    private static final double CY = TAILLE / 2.0 + 2.0;

    /**
     * De des unites : face 0 a 9, chiffre ecrit au centre comme sur
     * un vrai D10.
     */
    public String dataUri(int valeur) {
        int face = Math.floorMod(valeur, 10);
        return svg(texteChiffre(Integer.toString(face), 30, CY + 10.5));
    }

    /**
     * De des dizaines : chiffre "00", "10", ..., "90" ecrit au centre,
     * comme sur un vrai de de dizaines de D100.
     */
    public String dataUriDizaines(int dizaines) {
        int valeur = Math.floorMod(dizaines, 10) * 10;
        String chiffres = String.format(java.util.Locale.ROOT, "%02d", valeur);
        return svg(texteChiffre(chiffres, 24, CY + 9.0));
    }

    /**
     * Element SVG ecrivant un chiffre au centre du de, dans la
     * typographie des faces d'un vrai D10.
     */
    private String texteChiffre(String chiffres, int taillePolice, double y) {
        return "<text x='" + String.format(java.util.Locale.ROOT, "%.1f", CX)
                + "' y='" + String.format(java.util.Locale.ROOT, "%.1f", y)
                + "' font-family='Georgia, serif' font-size='" + taillePolice + "' font-weight='bold'"
                + " fill='#2a2114' text-anchor='middle'>" + chiffres + "</text>";
    }

    private String svg(String contenu) {
        String svg = "<svg xmlns='http://www.w3.org/2000/svg' width='" + TAILLE + "' height='" + TAILLE + "'"
                + " viewBox='0 0 " + TAILLE + " " + TAILLE + "'>"
                + "<polygon points='" + pointsPolygone() + "' fill='#e8dcc0' stroke='#5a4a30' stroke-width='3'/>"
                + contenu
                + "</svg>";
        return "data:image/svg+xml;base64,"
                + Base64.getEncoder().encodeToString(svg.getBytes(StandardCharsets.UTF_8));
    }

    private String pointsPolygone() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2 + i * 2 * Math.PI / 10;
            double x = CX + RAYON * Math.cos(angle);
            double y = CY + RAYON * Math.sin(angle);
            if (i > 0) {
                sb.append(' ');
            }
            sb.append(String.format(java.util.Locale.ROOT, "%.1f,%.1f", x, y));
        }
        return sb.toString();
    }

}
