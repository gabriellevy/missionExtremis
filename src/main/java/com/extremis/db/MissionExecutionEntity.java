package com.extremis.db;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import com.extremis.core.LigneJournal;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "mission_executions")
public class MissionExecutionEntity {
    public enum Status { IN_PROGRESS, FINISHED, ABANDONED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mission_id", length = 64)
    private String missionId;

    private String missionTitle;

    @Enumerated(EnumType.STRING)
    private Status status = Status.IN_PROGRESS;

    private Instant startedAt;

    private Instant finishedAt;

    private boolean teamWiped;

    @Column(name = "evenement_courant", length = 128)
    private String evenementCourant;

    private Instant heureEffetCourant;

    private boolean reussie;

    @Column(name = "jets_effectues")
    private Long jetsEffectues;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, mappedBy = "execution")
    @org.hibernate.annotations.OnDelete(action = org.hibernate.annotations.OnDeleteAction.CASCADE)
    private List<ExecutionTeamMemberEntity> team = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, mappedBy = "execution")
    @org.hibernate.annotations.OnDelete(action = org.hibernate.annotations.OnDeleteAction.CASCADE)
    private List<ExecutionLogLineEntity> logLines = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, mappedBy = "execution")
    @org.hibernate.annotations.OnDelete(action = org.hibernate.annotations.OnDeleteAction.CASCADE)
    private List<ExecutionAjustementEntity> ajustements = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, mappedBy = "execution")
    @org.hibernate.annotations.OnDelete(action = org.hibernate.annotations.OnDeleteAction.CASCADE)
    private List<ExecutionCompteurEntity> compteurs = new ArrayList<>();

    public MissionExecutionEntity() {}

    public MissionExecutionEntity(String missionId, String missionTitle, Instant startedAt) {
        this.missionId = missionId;
        this.missionTitle = missionTitle;
        this.startedAt = startedAt;
    }

    public Long getId() { return id; }
    public String getMissionId() { return missionId; }
    public String getMissionTitle() { return missionTitle; }
    public Status getStatus() { return status; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public boolean isTeamWiped() { return teamWiped; }
    public String getEvenementCourant() { return evenementCourant; }
    public Instant getHeureEffetCourant() { return heureEffetCourant; }
    public boolean isReussie() { return reussie; }
    public long getJetsEffectues() { return jetsEffectues == null ? 0L : jetsEffectues; }
    public List<ExecutionAjustementEntity> getAjustements() { return ajustements; }
    public List<ExecutionCompteurEntity> getCompteurs() { return compteurs; }
    public List<ExecutionTeamMemberEntity> getTeam() { return team; }
    public List<ExecutionLogLineEntity> getLogLines() { return logLines; }

    public void setStatus(Status status) { this.status = status; }
    public void setFinishedAt(Instant finishedAt) { this.finishedAt = finishedAt; }
    public void setTeamWiped(boolean teamWiped) { this.teamWiped = teamWiped; }
    public void setEvenementCourant(String evenementCourant) { this.evenementCourant = evenementCourant; }
    public void setHeureEffetCourant(Instant heureEffetCourant) { this.heureEffetCourant = heureEffetCourant; }
    public void setReussie(boolean reussie) { this.reussie = reussie; }
    public void setJetsEffectues(long jetsEffectues) { this.jetsEffectues = jetsEffectues; }

    public void addAjustement(String evenementId, int ajustement) {
        ajustements.stream()
                .filter(a -> evenementId.equals(a.getEvenementId()))
                .findFirst()
                .ifPresentOrElse(
                        a -> a.setAjustement(ajustement),
                        () -> ajustements.add(new ExecutionAjustementEntity(this, evenementId, ajustement)));
    }

    public void addCompteur(String nomCompteur, int valeur) {
        compteurs.stream()
                .filter(c -> nomCompteur.equals(c.getNomCompteur()))
                .findFirst()
                .ifPresentOrElse(
                        c -> c.setValeur(valeur),
                        () -> compteurs.add(new ExecutionCompteurEntity(this, nomCompteur, valeur)));
    }

    public void remplacerCompteurs(java.util.Map<String, Integer> valeurs) {
        compteurs.removeIf(c -> !valeurs.containsKey(c.getNomCompteur()));
        valeurs.forEach(this::addCompteur);
    }

    public void addLogLine(String line) {
        logLines.add(new ExecutionLogLineEntity(this, logLines.size(), line));
    }

    public void addLogLine(LigneJournal ligne) {
        if (ligne.aUnJet()) {
            logLines.add(new ExecutionLogLineEntity(this, logLines.size(), ligne.texte(),
                    "jet", ligne.jet().dizaines(), ligne.jet().unites(), ligne.reussite()));
        } else {
            String type = switch (ligne.type()) {
                case TITRE -> "titre";
                case AMBIANCE -> "ambiance";
                case JOKER -> "joker";
                case TEXTE -> null;
            };
            logLines.add(new ExecutionLogLineEntity(this, logLines.size(), ligne.texte(), type, null, null));
        }
    }

    public void addTeamMember(ExecutionTeamMemberEntity member) {
        member.setExecution(this);
        team.add(member);
    }

    public void remplacerEquipe(java.util.List<ExecutionTeamMemberEntity> membres) {
        java.util.Map<String, ExecutionTeamMemberEntity> existants = new java.util.LinkedHashMap<>();
        for (ExecutionTeamMemberEntity m : team) {
            existants.put(m.getCharacterId(), m);
        }
        team.removeIf(m -> membres.stream().noneMatch(v -> v.getCharacterId().equals(m.getCharacterId())));
        for (ExecutionTeamMemberEntity membre : membres) {
            ExecutionTeamMemberEntity existant = existants.get(membre.getCharacterId());
            if (existant == null) {
                addTeamMember(membre);
            } else {
                existant.setVitalite(membre.getVitalite());
                existant.setSangFroid(membre.getSangFroid());
                existant.setAlive(membre.isAlive());
                existant.setExclu(membre.isExclu());
            }
        }
    }
}
