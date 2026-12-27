package com.extremis.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Migrations de schema imperatives a la main : Hibernate (ddl-auto=update) ne
 * renomme jamais une colonne et data.sql est decoupe sur les ';' (les blocs
 * PL/pgSQL DO $$ ... $$ y sont donc tronques). Ce runner s'execute avant le
 * CharacterSeeder (@Order) et reste idempotent.
 */
@Component
@Order(0)
public class SchemaMigrator implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SchemaMigrator.class);

    private final JdbcTemplate jdbc;

    public SchemaMigrator(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        creerTableCompteursSiAbsente();
        renommerColonneSiPresente("characters", "role", "carriere");
        renommerColonneSiPresente("characters", "health", "vitalite");
        renommerColonneSiPresente("execution_team_members", "health", "vitalite");
        ajouterColonneSiAbsente("characters", "sang_froid");
        ajouterColonneDepartSiAbsente("characters", "vitalite_depart", "vitalite");
        ajouterColonneDepartSiAbsente("characters", "sang_froid_depart", "sang_froid");
        initialiserValeursDeDepart("characters", "vitalite_depart", "vitalite");
        initialiserValeursDeDepart("characters", "sang_froid_depart", "sang_froid");
        rendreCascadeSiNecessaire("execution_log_lines", "execution_id", "mission_executions");
        rendreCascadeSiNecessaire("execution_team_members", "execution_id", "mission_executions");
        rendreCascadeSiNecessaire("execution_ajustements", "execution_id", "mission_executions");
        rendreCascadeSiNecessaire("execution_compteurs", "execution_id", "mission_executions");
        migrerExecutionEvenementCourant();
        ajouterColonneBooleenneSiAbsente("execution_team_members", "exclu");
        ajouterColonneSiAbsente("execution_team_members", "sang_froid");
        deplacerSpecialitesDesTraits();
        ajouterColonnesJetDeDesLogs();
        ajouterColonneBigintSiAbsente("mission_executions", "jets_effectues");
        ajouterColonneBooleenneSiAbsente("characters", "recrute");
        marquerRecrutesExistants();
        supprimerContrainteLieuSiPresente();
        attribuerLieuxAuHasardSiAbsents();
        renommerLieuParis6eEnLuxembourg();
    }

    /**
     * Le lieu "Paris 6e" est devenu le quartier Luxembourg (wiki, page
     * "Luxembourg") : les personnages persistes avec l'ancien nom du
     * lieu sont migrés, une seule fois. Les lignes sont lues puis
     * mises à jour par identifiant : la contrainte de verification du
     * colonne lieu, recreee par Hibernate avec la nouvelle liste de
     * lieux, refuse le litteral de l'ancien lieu dans un UPDATE.
     */
    private void renommerLieuParis6eEnLuxembourg() {
        if (!colonneExiste("characters", "lieu")) {
            return;
        }
        List<Map<String, Object>> personnages = jdbc.queryForList(
                "SELECT id, lieu FROM characters WHERE lieu IS NOT NULL");
        int lignes = 0;
        for (Map<String, Object> personnage : personnages) {
            if ("PARIS_6E".equals(String.valueOf(personnage.get("lieu")))) {
                lignes += jdbc.update("UPDATE characters SET lieu = ? WHERE id = ?",
                        "LUXEMBOURG", personnage.get("id"));
            }
        }
        if (lignes > 0) {
            log.info("{} personnages migrés du lieu Paris 6e vers le quartier Luxembourg", lignes);
        }
    }

    /**
     * Hibernate 6 avait cree une contrainte CHECK characters_lieu_check avec
     * l'ancienne liste de lieux (sans TANIS ni les lieux de la mission de
     * l'arche perdue) : les inserts et updates de personnages tires au hasard
     * vers ces nouveaux lieux echouent. On retire la contrainte, idempotent.
     */
    private void supprimerContrainteLieuSiPresente() {
        Integer present = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.table_constraints"
                        + " WHERE lower(table_name) = 'characters' AND constraint_name = 'characters_lieu_check'",
                Integer.class);
        if (present == null || present == 0) {
            return;
        }
        jdbc.execute("ALTER TABLE characters DROP CONSTRAINT characters_lieu_check");
        log.info("Contrainte characters_lieu_check supprimee (ancienne liste de lieux)");
    }

    /**
     * Les personnages anterieurs au concept de lieu n'en ont pas :
     * on leur attribue un lieu tire au hasard, une seule fois.
     */
    private void attribuerLieuxAuHasardSiAbsents() {
        if (!colonneExiste("characters", "lieu")) {
            return;
        }
        List<String> ids = jdbc.queryForList(
                "SELECT id FROM characters WHERE lieu IS NULL", String.class);
        for (String id : ids) {
            jdbc.update("UPDATE characters SET lieu = ? WHERE id = ?",
                    com.extremis.core.Lieu.auHasard().name(), id);
        }
        if (!ids.isEmpty()) {
            log.info("Lieu attribue au hasard a {} personnages", ids.size());
        }
    }

    /**
     * Avant l'onglet personnages en deux colonnes, le recrutement creait une
     * copie "rec-..." du personnage : ces copies sont les personnages deja
     * recrutes, on les marque comme tels.
     */
    private void marquerRecrutesExistants() {
        int lignes = jdbc.update("UPDATE characters SET recrute = true WHERE id LIKE 'rec-%'");
        if (lignes > 0) {
            log.info("{} personnages recrutes marques d'apres leurs anciennes copies rec-", lignes);
        }
    }

    void creerTableCompteursSiAbsente() {
        if (tableExiste("execution_compteurs")) {
            return;
        }
        jdbc.execute("CREATE TABLE execution_compteurs ("
                + "id bigint GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY, "
                + "execution_id bigint NOT NULL, "
                + "nom_compteur varchar(128) NOT NULL, "
                + "valeur integer NOT NULL, "
                + "CONSTRAINT fk_execution_compteurs_execution FOREIGN KEY (execution_id) "
                + "REFERENCES mission_executions(id) ON DELETE CASCADE)");
        log.info("Table execution_compteurs creee");
    }

    private void ajouterColonneBigintSiAbsente(String table, String colonne) {
        if (!colonneExiste(table, colonne)) {
            jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + colonne + " bigint NOT NULL DEFAULT 0");
            log.info("Colonne {} ajoutee a la table {}", colonne, table);
        } else {
            // Hibernate a pu creer la colonne en nullable avant ce
            // migrateur : renseigne les NULL puis rends la colonne
            // NOT NULL pour eviter les erreurs sur les anciennes lignes
            jdbc.update("UPDATE " + table + " SET " + colonne + " = 0 WHERE " + colonne + " IS NULL");
            jdbc.execute("ALTER TABLE " + table + " ALTER COLUMN " + colonne + " SET NOT NULL");
        }
    }

    /**
     * Les lignes de journal d'un test D100 conservent le jet sous forme
     * de deux des a dix faces (dizaines + unites) pour pouvoir etre
     * reaffichees sous forme d'images apres un redemarrage.
     */
    private void ajouterColonnesJetDeDesLogs() {
        ajouterColonneTexteSiAbsente("execution_log_lines", "type", 16);
        ajouterColonneEntiereSiAbsente("execution_log_lines", "de_dizaines");
        ajouterColonneEntiereSiAbsente("execution_log_lines", "de_unites");
    }

    /**
     * Migration du modele lineaire (next_event_index + last_event_time en
     * texte) vers le modele evenement courant du wiki : colonnes
     * evenement_courant, heure_effet_courant et reussie. Hibernate
     * ddl-auto=update ne fait pas les renommages et peut laisser la base
     * anterieure incoherente (colonne reussie absente par exemple).
     */
    private void migrerExecutionEvenementCourant() {
        ajouterColonneTexteSiAbsente("mission_executions", "evenement_courant");
        ajouterColonneHorodatageSiAbsente("mission_executions", "heure_effet_courant");
        ajouterColonneBooleenneSiAbsente("mission_executions", "reussie");
        supprimerColonneSiPresente("mission_executions", "next_event_index");
        supprimerColonneSiPresente("mission_executions", "last_event_time");
    }

    private void ajouterColonneTexteSiAbsente(String table, String colonne) {
        ajouterColonneTexteSiAbsente(table, colonne, 128);
    }

    private void ajouterColonneTexteSiAbsente(String table, String colonne, int longueur) {
        if (!colonneExiste(table, colonne)) {
            jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + colonne + " varchar(" + longueur + ")");
            log.info("Colonne {} ajoutee a la table {}", colonne, table);
        }
    }

    private void ajouterColonneEntiereSiAbsente(String table, String colonne) {
        if (!colonneExiste(table, colonne)) {
            jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + colonne + " integer");
            log.info("Colonne {} ajoutee a la table {}", colonne, table);
        }
    }

    private void ajouterColonneHorodatageSiAbsente(String table, String colonne) {
        if (!colonneExiste(table, colonne)) {
            jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + colonne + " timestamp");
            log.info("Colonne {} ajoutee a la table {}", colonne, table);
        }
    }

    private void ajouterColonneBooleenneSiAbsente(String table, String colonne) {
        if (!colonneExiste(table, colonne)) {
            jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + colonne + " boolean NOT NULL DEFAULT false");
            log.info("Colonne {} ajoutee a la table {}", colonne, table);
        }
    }

    private void supprimerColonneSiPresente(String table, String colonne) {
        if (colonneExiste(table, colonne)) {
            jdbc.execute("ALTER TABLE " + table + " DROP COLUMN " + colonne);
            log.info("Colonne {} supprimee de la table {}", colonne, table);
        }
    }

    /**
     * Les specialites etaient stockees comme des traits avant d'avoir leur
     * propre table : on les deplace (une seule fois) vers character_specialites.
     */
    private void deplacerSpecialitesDesTraits() {
        Integer nb = jdbc.queryForObject(
                "SELECT COUNT(*) FROM character_traits WHERE name LIKE '%+%'", Integer.class);
        if (nb == null || nb == 0) {
            return;
        }
        jdbc.execute("INSERT INTO character_specialites (owner_id, nom) "
                + "SELECT owner_id, name FROM character_traits WHERE name LIKE '%+%'");
        jdbc.execute("DELETE FROM character_traits WHERE name LIKE '%+%'");
        log.info("Specialites deplacees de character_traits vers character_specialites");
    }

    /**
     * Hibernate ne recree pas une cle etrangere existante en ON DELETE CASCADE
     * (ddl-auto=update) : sur une base ancienne, la FK reste en NO ACTION et le
     * deleteAll() de reinitialiserUsine() echoue. On la recree a la main.
     */
    private void rendreCascadeSiNecessaire(String tableEnfant, String colonneFk, String tableParente) {
        String contrainte = nomContrainte(tableEnfant, colonneFk);
        if (contrainte == null) {
            return;
        }
        Integer cascade = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.referential_constraints"
                        + " WHERE constraint_name = ? AND delete_rule = 'CASCADE'",
                Integer.class, contrainte);
        if (cascade != null && cascade > 0) {
            return;
        }
        jdbc.execute("ALTER TABLE " + tableEnfant + " DROP CONSTRAINT " + contrainte);
        jdbc.execute("ALTER TABLE " + tableEnfant + " ADD CONSTRAINT " + contrainte
                + " FOREIGN KEY (" + colonneFk + ") REFERENCES " + tableParente + " (id) ON DELETE CASCADE");
        log.info("Cle etrangere {}({}) recreee en ON DELETE CASCADE", tableEnfant, colonneFk);
    }

    private String nomContrainte(String tableEnfant, String colonneFk) {
        var resultats = jdbc.queryForList(
                "SELECT tc.constraint_name FROM information_schema.table_constraints tc"
                        + " JOIN information_schema.key_column_usage kcu ON kcu.constraint_name = tc.constraint_name"
                        + " WHERE tc.constraint_type = 'FOREIGN KEY' AND lower(tc.table_name) = lower(?)"
                        + " AND lower(kcu.column_name) = lower(?)",
                String.class, tableEnfant, colonneFk);
        return resultats.isEmpty() ? null : resultats.get(0);
    }

    private boolean tableExiste(String table) {
        Integer nb = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE lower(table_name) = lower(?)",
                Integer.class, table);
        return nb != null && nb > 0;
    }

    private boolean colonneExiste(String table, String colonne) {
        Integer nb = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE lower(table_name) = lower(?) AND lower(column_name) = lower(?)",
                Integer.class, table, colonne);
        return nb != null && nb > 0;
    }

    private void renommerColonneSiPresente(String table, String ancienNom, String nouveauNom) {
        if (colonneExiste(table, ancienNom) && !colonneExiste(table, nouveauNom)) {
            jdbc.execute("ALTER TABLE " + table + " RENAME COLUMN " + ancienNom + " TO " + nouveauNom);
            log.info("Colonne {}.{} renommee en {}", table, ancienNom, nouveauNom);
        }
    }

    private void ajouterColonneSiAbsente(String table, String colonne) {
        if (!colonneExiste(table, colonne)) {
            jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + colonne + " integer NOT NULL DEFAULT 10");
            log.info("Colonne {} ajoutee a la table {}", colonne, table);
        }
    }

    /**
     * Ajoute une colonne de valeur de depart (vitalite_depart, sang_froid_depart)
     * pour afficher "valeur actuelle / valeur de depart" dans les profils.
     */
    private void ajouterColonneDepartSiAbsente(String table, String colonne, String colonneSource) {
        if (!colonneExiste(table, colonne)) {
            jdbc.execute("ALTER TABLE " + table + " ADD COLUMN " + colonne
                    + " integer NOT NULL DEFAULT 10");
            jdbc.execute("UPDATE " + table + " SET " + colonne + " = " + colonneSource);
            log.info("Colonne {} ajoutee a la table {}", colonne, table);
        }
    }

    /**
     * Hibernate (ddl-auto=update) cree ces colonnes avec la valeur par defaut 10
     * avant ce migrateur : on reprend alors la valeur actuelle comme point de
     * depart pour les personnages deja en base.
     */
    private void initialiserValeursDeDepart(String table, String colonne, String colonneSource) {
        int lignes = jdbc.update("UPDATE " + table + " SET " + colonne + " = " + colonneSource
                + " WHERE " + colonne + " = 10 AND " + colonneSource + " <> 10");
        if (lignes > 0) {
            log.info("{} valeurs de depart ({}) initialisees dans {}", lignes, colonne, table);
        }
    }
}
