package com.extremis.db;

import com.extremis.core.Competence;
import com.extremis.core.Lieu;
import com.extremis.core.ViceEtVertu;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Insere un catalogue temporaire de personnages disponibles au recrutement,
 * inspire des sous-pages "Persos - catalogue" du wiki. Idempotent.
 */
@Component
@Order(10)
public class CharacterSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(CharacterSeeder.class);

    private final CharacterRepository repository;

    public CharacterSeeder(CharacterRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            semerNouveauxPersonnages();
            return;
        }
        semerCatalogue();
    }

    /** Ajoute au catalogue les personnages apparus apres la premiere version, sur une base existante. */
    @Transactional
    public void semerNouveauxPersonnages() {
        boolean[] ajoute = {false};
        repository.findById("seed-02").filter(c -> c.getName().equals("Jean-Paul Marat")).ifPresent(c -> {
            repository.delete(c);
            log.info("Personnage seed-02 (Jean-Paul Marat) retire du catalogue");
            ajoute[0] = true;
        });
        if (!repository.existsById("seed-02")) {
            genereMiladyDeLise();
            ajoute[0] = true;
        }
        if (!repository.existsById("seed-03") || repository.findById("seed-03").stream()
                .anyMatch(c -> c.getName().equals("Voltaire"))) {
            repository.findById("seed-03").ifPresent(c -> {
                repository.delete(c);
                log.info("Personnage seed-03 (Voltaire) retire du catalogue");
            });
        }
        if (!repository.existsById("seed-03")) {
            genereLacenaire();
            ajoute[0] = true;
        }
        if (!repository.existsById("seed-11")) {
            generePereDamianKarras();
            ajoute[0] = true;
        }
        if (!repository.existsById("seed-12")) {
            genereJeanTrenton();
            ajoute[0] = true;
        }
        repository.findById("seed-05").filter(c -> c.getName().equals("Arsene Lupin")).ifPresent(c -> {
            repository.delete(c);
            log.info("Personnage seed-05 (Arsene Lupin) retire du catalogue");
            ajoute[0] = true;
        });
        if (!repository.existsById("seed-05")) {
            genereDavid();
            ajoute[0] = true;
        }
        repository.findById("seed-06").filter(c -> c.getName().equals("Albios le barde")).ifPresent(c -> {
            repository.delete(c);
            log.info("Personnage seed-06 (Albios le barde) retire du catalogue");
            ajoute[0] = true;
        });
        if (!repository.existsById("seed-06")) {
            genereLune();
            ajoute[0] = true;
        }
        repository.findById("seed-08").filter(c -> c.getName().equals("Odysseus")).ifPresent(c -> {
            repository.delete(c);
            log.info("Personnage seed-08 (Odysseus) retire du catalogue");
            ajoute[0] = true;
        });
        if (!repository.existsById("seed-08")) {
            genereMamieMahjong();
            ajoute[0] = true;
        }
        repository.findById("seed-10").filter(c -> c.getName().equals("Welf Schwarzschutze")).ifPresent(c -> {
            repository.delete(c);
            log.info("Personnage seed-10 (Welf Schwarzschutze) retire du catalogue");
            ajoute[0] = true;
        });
        if (!repository.existsById("seed-10")) {
            generePavelKortchagine();
            ajoute[0] = true;
        }
        repository.findById("seed-11").ifPresent(c -> {
            if (c.getMaitrises().isEmpty()) {
                c.addMaitrise("Exorcisme");
                c.addMaitrise("Théologie");
                repository.save(c);
                log.info("Maîtrises Exorcisme et Théologie ajoutees au Père Damian Karras");
            }
        });
        if (!repository.existsById("seed-14")) {
            genereLeRatisseur();
            ajoute[0] = true;
        }
        if (ajoute[0]) {
            log.info("Personnages manquants ajoutes au catalogue");
        }
        repository.findById("seed-09").filter(c -> !(c.getCarriere().equals("voyou") && c.getVitaliteDepart() == 13)).ifPresent(c -> {
            repository.delete(c);
            log.info("Personnage seed-09 (Vidocq, ancienne version) retire du catalogue");
            ajoute[0] = true;
        });
        if (!repository.existsById("seed-09")) {
            genereVidocq();
            ajoute[0] = true;
        }
        repository.findById("seed-01").ifPresent(c -> {
            repository.delete(c);
            log.info("Personnage seed-01 (Alphonse Hercule de Gascoigne) retire du catalogue");
        });
        if (!repository.existsById("seed-13")) {
            genereChigur();
            ajoute[0] = true;
        }
        repository.findById("seed-13").filter(c -> c.getVitaliteDepart() != 17 || c.getSangFroidDepart() != 19).ifPresent(c -> {
            c.setVitaliteDepart(17);
            c.setVitalite(17);
            c.setSangFroidDepart(19);
            c.setSangFroid(19);
            repository.save(c);
            log.info("Vitalité et sang-froid de Chigur corrigés (17/19)");
            ajoute[0] = true;
        });
        repository.findById("seed-13")
                .filter(c -> c.getInventory().stream().noneMatch(i -> "Fusil à pompe silencieux".equals(i.getLabel())))
                .ifPresent(c -> {
                    c.getInventory().removeIf(i -> "Pistolet".equals(i.getLabel()));
                    c.addItem("Fusil à pompe silencieux");
                    repository.save(c);
                    log.info("Fusil à pompe silencieux de Chigur ajoute a son inventaire");
                    ajoute[0] = true;
                });
    }

    /**
     * Fiche wiki "Le Ratisseur" (perso skaven du catalogue) : ferrailleur
     * de 45 ans vivant sur sa péniche, base de competences 30.
     * Vitalite et sang-froid deduits des caracs (formule du wiki) :
     * 14 et 15.
     */
    private void genereLeRatisseur() {
        seed("seed-14", "Le Ratisseur", "Skavens", "capitaine de péniche ferrailleur",
                new Competence[]{Competence.CHARME, Competence.COMMANDEMENT, Competence.CREDIT_SOCIAL,
                        Competence.ELOQUENCE, Competence.ENDURANCE, Competence.EVALUATION,
                        Competence.FORCE, Competence.FORCE_MENTALE, Competence.HABILETE,
                        Competence.INTELLIGENCE, Competence.MARCHANDAGE, Competence.PERCEPTION,
                        Competence.PERIPLE},
                new int[]{-13, 5, -10, -3, 10, 20, -15, -10, 20, 20, 22, 15, 8},
                new String[]{ViceEtVertu.VALEUREUX.vice(), ViceEtVertu.TRAVAILLEUR.vertu(),
                        ViceEtVertu.ARTIFICIALISTE.vertu()}, 30);
        repository.findById("seed-14").ifPresent(c -> {
            c.addSpecialite("Égouts + 20");
            c.addMaitrise("Nyctalope");
            c.addMaitrise("Natation");
            c.addMaitrise("Cuisinier");
            c.addMaitrise("Mécanique");
            c.addMaitrise("Navigation fluviale");
            c.addMaitrise("Résistance/Volonté");
            c.setVitaliteDepart(14);
            c.setVitalite(14);
            c.setSangFroidDepart(15);
            c.setSangFroid(15);
            c.setDescription("Ferrailleur de 45 ans, il vit et travaille sur une barge de fleuve transportant "
                    + "des débris métalliques, très attaché à sa péniche qu'il traîne sur les canaux "
                    + "(notamment le canal Saint-Martin). Ancien mousse, il a tenté d'étudier pour devenir "
                    + "capitaine de navire mais a échoué et est devenu capitaine de barge, un peu aigri. "
                    + "Vécus : a fait plusieurs longs voyages en Amérique du Sud et en Asie ; a vu un marin "
                    + "passer par-dessus bord pendant une terrible tempête ; a contracté la lèpre au temps "
                    + "où il vivait dans les tunnels pollués des Skavens. Handicaps : peur des tempêtes, "
                    + "unijambiste (jambe de bois), parasite de la volonté, lèpre récurrente.");
            repository.save(c);
        });
    }

    private void genereChigur() {
        seed("seed-13", "Chigur", "Achéron", "assassin",
                new Competence[]{Competence.CHANCE, Competence.CHARME, Competence.CREDIT_SOCIAL,
                        Competence.DISCRETION, Competence.ELOQUENCE, Competence.FORCE, Competence.FORCE_MENTALE,
                        Competence.INTELLIGENCE, Competence.INTIMIDATION, Competence.INTUITION,
                        Competence.MARCHANDAGE, Competence.TIR, Competence.VOLONTE},
                new int[]{20, -13, -15, 5, -3, -5, 10, 8, 5, -3, -3, 20, 10},
                new String[]{ViceEtVertu.SOCIABLE.vice(), ViceEtVertu.BIENVEILLANT.vice()}, 30);
        repository.findById("seed-13").ifPresent(c -> {
            c.setDescription("Chigur est en théorie un enquêteur mais sa vraie passion est l’assassinat. Il le pratique de manière opportuniste "
                    + "pour son plaisir de psychopathe, même si il essaye de se faire payer pour cela. Sa chance insolente et sa cruauté en font une "
                    + "inquiétante incarnation de la mort qu’il vaudrait probablement mieux éliminer qu’employer, mais pour une raison inconnue les "
                    + "routines prédictives affirment que son existence favorise l’équilibre de la constitution. Donc il est malheureusement là pour "
                    + "rester.");
            c.addItem("Fusil à pompe silencieux");
            c.setVitaliteDepart(17);
            c.setVitalite(17);
            c.setSangFroidDepart(19);
            c.setSangFroid(19);
            repository.save(c);
        });
    }

    private void genereVidocq() {
        seed("seed-09", "Vidocq", "Saabi", "voyou",
                new Competence[]{Competence.ARMES_CORPS_A_CORPS, Competence.BAGARRE, Competence.DISCRETION,
                        Competence.ELOQUENCE, Competence.ENDURANCE, Competence.HABILETE, Competence.INTIMIDATION,
                        Competence.MARCHANDAGE, Competence.RAGOT, Competence.REFLEXES},
                new int[]{10, 5, 10, -5, -10, 5, 5, 10, 10, -6},
                new String[]{ViceEtVertu.LOYAL.vice(), ViceEtVertu.CHASTE.vice()}, 30);
        repository.findById("seed-09").ifPresent(c -> {
            c.setVitaliteDepart(13);
            c.setVitalite(13);
            c.setSangFroidDepart(14);
            c.setSangFroid(14);
            c.setDescription("Fils de bourgeois aux penchants malhonnêtes, Vidocq va de vols en bagarre en passant "
                    + "par les tripots et les bordels. Grand et costaud, de compagnie agréable bien qu'un peu "
                    + "rustaud. Vécus : poète raté, gros joueur malchanceux.");
            repository.save(c);
        });
    }

    private void genereLacenaire() {
        seed("seed-03", "Lacenaire", "aucune", "chef de bande",
                new Competence[]{Competence.ARMES_CORPS_A_CORPS, Competence.COMMANDEMENT, Competence.INTIMIDATION,
                        Competence.INTUITION, Competence.PERCEPTION, Competence.RAGOT, Competence.TIR},
                new int[]{10, 15, 20, 5, 10, 20, 10},
                new String[]{ViceEtVertu.HUMBLE.vice(), ViceEtVertu.EMPATHIQUE.vice()}, 30);
        repository.findById("seed-03").ifPresent(c -> {
            c.setVitaliteDepart(15);
            c.setVitalite(15);
            c.setSangFroidDepart(15);
            c.setSangFroid(15);
            c.setDescription("Sociopathe aigri et menaçant, Lacenaire combine sa malveillance avec une culture, "
                    + "une élégance et une intelligence peu communes. Par mépris pour l'humanité il refuse le système "
                    + "des coteries et vit en marge de la société par choix. Il dirige une bande de truands "
                    + "qui lui sont tout dévoués.");
            repository.save(c);
        });
    }

    private void genereJeanTrenton() {
        seed("seed-12", "Jean Trenton", "jacobin", "enquêteur",
                new Competence[]{Competence.ANIMAUX, Competence.COMMANDEMENT, Competence.ELOQUENCE, Competence.INTIMIDATION,
                        Competence.MAGIE, Competence.PERCEPTION, Competence.PROTECTION_DU_CONSUL, Competence.RAGOT,
                        Competence.VIGILANCE},
                new int[]{-2, 2, 14, 12, -4, 15, 34, 15, 10},
                new String[]{ViceEtVertu.CARTESIEN.vertu(), ViceEtVertu.NAIF.vice()}, 24);
        repository.findById("seed-12").ifPresent(c -> {
            c.setVitaliteDepart(13);
            c.setVitalite(13);
            c.setSangFroidDepart(13);
            c.setSangFroid(13);
            c.setDescription("Jean Trenton est un reflet, c'est à dire un personnage créé par un génie du divertissement "
                    + "au point d'être incarné par la volonté de ses innombrables fans.");
            repository.save(c);
        });
    }

    private void generePavelKortchagine() {
        seed("seed-10", "Pavel Kortchagine", "jacobin", "Lycéen",
                new Competence[]{Competence.ANIMAUX, Competence.CHANCE, Competence.COMMANDEMENT,
                        Competence.ELOQUENCE, Competence.INTELLIGENCE, Competence.INTIMIDATION,
                        Competence.MARCHANDAGE, Competence.VIGILANCE, Competence.VOLONTE},
                new int[]{-5, 30, 10, 10, 1, 5, -5, 5, -10},
                new String[]{ViceEtVertu.LOYAL.vertu(), ViceEtVertu.NAIF.vice()}, 30);
        repository.findById("seed-10").ifPresent(c -> {
            c.addMaitrise("Accordéon");
            c.addItem("Accordéon");
            c.addItem("Pistolet");
            c.setVitaliteDepart(18);
            c.setVitalite(18);
            c.setSangFroidDepart(18);
            c.setSangFroid(18);
            c.setDescription("Héros du roman « Et l'acier fut trempé » de Nicolas Ostrovski : "
                    + "lycéen de 16 ans de la coterie des jacobins, volontaire et dévoué à la cause révolutionnaire. "
                    + "Loyal mais méfiant, il joue de l'accordéon et porte un pistolet.");
            repository.save(c);
        });
    }

    private void genereMiladyDeLise() {
        seed("seed-02", "Milady de Lise", "Saabi", "espionne",
                new Competence[]{Competence.ARMES_CORPS_A_CORPS, Competence.DISCRETION, Competence.ENDURANCE,
                        Competence.HABILETE, Competence.MARCHANDAGE, Competence.PERCEPTION,
                        Competence.PROTECTION_DU_CONSUL, Competence.RICHESSE},
                new int[]{10, 20, -20, 10, 20, 10, 10, -10},
                new String[]{ViceEtVertu.HUMBLE.vice(), ViceEtVertu.LOYAL.vice(2)}, 36);
        repository.findById("seed-02").ifPresent(c -> {
            c.addSpecialite("Jouer la comédie + 10");
            c.addSpecialite("Déguisement + 10");
            c.setVitaliteDepart(13);
            c.setVitalite(13);
            c.setSangFroidDepart(17);
            c.setSangFroid(17);
            c.setDescription("Espionne talentueuse et mythomane, elle a tout l'art d'une bonne agente, "
                    + "de la discrétion au marchandage. Elle est possédée par un esprit demoniaque et très belle, "
                    + "la peau bronzee dorée et les cheveux bruns. Elle est complètement devouée a sa coterie "
                    + "les Saabi, les seuls pour lesquels sa loyauté d'ordinaire douteuse devient sans faille.");
            repository.save(c);
        });
    }

    private void generePereDamianKarras() {
        seed("seed-11", "Père Damian Karras", "Cathare", "Curé",
                new Competence[]{Competence.ANIMAUX, Competence.ARMES_CORPS_A_CORPS, Competence.COMMANDEMENT, Competence.ELOQUENCE,
                        Competence.ENDURANCE, Competence.FORCE_MENTALE, Competence.INTUITION, Competence.MARCHANDAGE,
                        Competence.PERIPLE, Competence.PROTECTION_DU_CONSUL, Competence.RAGOT, Competence.RICHESSE,
                        Competence.TIR},
                new int[]{9, 5, 5, 15, 9, 15, 15, -9, 15, -10, 10, -10, -15},
                new String[]{ViceEtVertu.DESINTERESSE.vertu(), ViceEtVertu.CHASTE.vertu()}, 36);
        repository.findById("seed-11").ifPresent(c -> {
            if (c.getMaitrises().isEmpty()) {
                c.addMaitrise("Exorcisme");
                c.addMaitrise("Théologie");
            }
            c.setVitaliteDepart(19);
            c.setVitalite(19);
            c.setSangFroidDepart(18);
            c.setSangFroid(18);
            repository.save(c);
        });
    }

    private void genereDavid() {
        seed("seed-05", "David", "Achéron", "Lycéen",
                new Competence[]{Competence.CHARME, Competence.FORCE, Competence.FORCE_MENTALE,
                        Competence.INTELLIGENCE, Competence.INTIMIDATION, Competence.PROTECTION_DU_CONSUL,
                        Competence.VOLONTE},
                new int[]{-16, -8, 16, 8, 8, -10, 16},
                new String[]{ViceEtVertu.EMPATHIQUE.vice(), ViceEtVertu.BIENVEILLANT.vice()}, 33);
        repository.findById("seed-05").ifPresent(c -> {
            c.addMaitrise("Mentaliste");
            c.addSort("Lecture de pensées");
            c.addSort("Connaissance du temps écoulé");
            c.addSort("Influence insidieuse");
            c.addSort("Domination");
            c.setVitaliteDepart(15);
            c.setVitalite(15);
            c.setSangFroidDepart(18);
            c.setSangFroid(18);
            c.setDescription("Enfant sociopathique de 13 ans, à la nature inconnue et aux étranges pouvoirs mentaux. "
                    + "Il sent qu’il n’est pas de nature humaine, qu’il est né par accident parmi cette rare "
                    + "infanterie et qu’il doit l’éviter ou la dominer.");
            repository.save(c);
        });
    }

    private void genereLune() {
        seed("seed-06", "Lune", "Fériques", "mendiante",
                new Competence[]{Competence.ANIMAUX, Competence.CHANCE, Competence.COMMANDEMENT,
                        Competence.DISCRETION, Competence.EVALUATION, Competence.INTELLIGENCE,
                        Competence.INTUITION, Competence.REFLEXES, Competence.RICHESSE,
                        Competence.VIGILANCE, Competence.VOLONTE},
                new int[]{10, 20, -5, 10, -16, 0, 20, 20, -30, -20, 20},
                new String[]{ViceEtVertu.ARTIFICIALISTE.vice(), ViceEtVertu.CASANIER.vertu(),
                        ViceEtVertu.DISCIPLINE.vice()}, 24);
        repository.findById("seed-06").ifPresent(c -> {
            c.addSpecialite("Tromperie + 10");
            c.addSort("Brise légère");
            c.addSort("Sons et silence");
            c.addSort("Passe-muraille");
            c.setVitaliteDepart(12);
            c.setVitalite(12);
            c.setSangFroidDepart(14);
            c.setSangFroid(14);
            c.setDescription("Mendiante de 14 ans membre de la coterie des Fériques, "
                    + "elle maîtrise les sorts de l'air.");
            repository.save(c);
        });
    }

    private void genereMamieMahjong() {
        seed("seed-08", "Mamie mahjong", "Lotus blanc", "receleuse",
                new Competence[]{Competence.BAGARRE, Competence.CHANCE, Competence.DISCRETION,
                        Competence.HABILETE, Competence.INTIMIDATION, Competence.MARCHANDAGE,
                        Competence.RAGOT, Competence.RICHESSE, Competence.VOLONTE},
                new int[]{10, -5, 20, -3, 3, 20, 20, -3, 5},
                new String[]{ViceEtVertu.SOBRE.vice(), ViceEtVertu.PRODIGUE.vice(), ViceEtVertu.NAIF.vice()}, 30);
        repository.findById("seed-08").ifPresent(c -> {
            c.setVitaliteDepart(14);
            c.setVitalite(14);
            c.setSangFroidDepart(14);
            c.setSangFroid(14);
            c.addItem("Bijoux de grande valeur");
            c.addItem("Perruques de tous types avec épingles à cheveux de tous types");
            c.setDescription("Chinoise de 67 ans, grosse voire obèse, très maquillée avec des ongles "
                    + "très longs vernis en rouge. Elle est chauve et porte des perruques extravagantes coiffées "
                    + "de piques à cheveux chinois. Elle porte une profusion de bijoux : colliers de perles, "
                    + "colliers de jade, bagues à chaque doigt, bras chargés de bracelets d'or. Elle porte une "
                    + "tenue traditionnelle chinoise de couleur jaune. Elle se tient toujours assise, avec une amulette "
                    + "porte chance dans la main et un jeu de cartes sur elle. Handicaps : grosse (44), joueuse "
                    + "compulsive (34), doigts cassés par un client mécontent il y a longtemps.");
            repository.save(c);
        });
    }

    private void genereBaptisteLeMime() {
        seed("seed-04", "Baptiste le mime", "esthete", "mime",
                new Competence[]{Competence.BAGARRE, Competence.CHARME, Competence.DISCRETION,
                        Competence.EVALUATION, Competence.HABILETE, Competence.INTUITION,
                        Competence.MOUVEMENT, Competence.PERCEPTION, Competence.REFLEXES},
                new int[]{-5, 5, 5, 5, 10, 5, 10, 10, -10},
                new String[]{ViceEtVertu.CARTESIEN.vice(), ViceEtVertu.ESTHETE.vertu()}, 30);
        repository.findById("seed-04").ifPresent(c -> {
            c.setVitaliteDepart(15);
            c.setVitalite(15);
            c.setSangFroidDepart(14);
            c.setSangFroid(14);
            c.setDescription("Acteur mime de genie, doux et reveur.");
            repository.save(c);
        });
    }

    @Transactional
    public void semerCatalogue() {
        genereLacenaire();
        genereBaptisteLeMime();
        genereDavid();
        genereLune();
        seed("seed-07", "Casanova", "Culte du plaisir", "charlatan",
                new Competence[]{Competence.CHARME, Competence.ELOQUENCE, Competence.EVALUATION, Competence.INTIMIDATION,
                        Competence.INTUITION, Competence.MARCHANDAGE, Competence.PERCEPTION, Competence.PERIPLE,
                        Competence.PROTECTION_DU_CONSUL, Competence.RAGOT, Competence.RICHESSE, Competence.VIGILANCE},
                new int[]{25, 15, 10, -20, 10, 15, 20, 15, 5, 15, -20, -10},
                new String[]{ViceEtVertu.CHASTE.vice(2), ViceEtVertu.ESTHETE.vertu(), ViceEtVertu.SOCIABLE.vertu()}, 33);
        repository.findById("seed-07").ifPresent(c -> {
            c.setVitaliteDepart(15);
            c.setVitalite(15);
            c.setSangFroidDepart(15);
            c.setSangFroid(15);
            repository.save(c);
        });
        genereMamieMahjong();
        genereVidocq();
        generePavelKortchagine();
        generePereDamianKarras();
        genereJeanTrenton();
        genereChigur();
        genereLeRatisseur();
        log.info("Catalogue de personnages initialise : {} personnages", repository.count());
    }

    private void seed(String id, String name, String coterie, String carriere, Competence[] skills, int[] values, String[] traits,
                      int baseDeCompetences) {
        CharacterEntity c = new CharacterEntity(id, name);
        c.setCoterie(coterie);
        c.setLieu(Lieu.auHasard());
        c.setCarriere(carriere);
        c.setSkillBase(baseDeCompetences);
        for (int i = 0; i < skills.length; i++) {
            c.addSkill(skills[i], values[i]);
        }
        for (String trait : traits) {
            c.addTrait(trait);
        }
        repository.save(c);
    }
}
