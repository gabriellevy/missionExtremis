package com.extremis.db;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "execution_compteurs")
public class ExecutionCompteurEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "execution_id", nullable = false)
    private MissionExecutionEntity execution;

    @Column(name = "nom_compteur", length = 128, nullable = false)
    private String nomCompteur;

    @Column(nullable = false)
    private int valeur;

    public ExecutionCompteurEntity() {}

    public ExecutionCompteurEntity(MissionExecutionEntity execution, String nomCompteur, int valeur) {
        this.execution = execution;
        this.nomCompteur = nomCompteur;
        this.valeur = valeur;
    }

    public String getNomCompteur() { return nomCompteur; }
    public int getValeur() { return valeur; }
    public MissionExecutionEntity getExecution() { return execution; }

    public void setExecution(MissionExecutionEntity execution) { this.execution = execution; }
    public void setValeur(int valeur) { this.valeur = valeur; }
}
