
package ma.universite.gestion_scolarite.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "code_suivi")
public class CodeSuivi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_code")
    private Long idCode;

    @Column(name = "empreinte_code", nullable = false)
    private String empreinteCode;

    @Column(name = "date_envoi", nullable = false)
    private LocalDateTime dateEnvoi;

    @Column(name = "date_expiration", nullable = false)
    private LocalDateTime dateExpiration;

    @Column(name = "nb_tentatives", nullable = false)
    private int nbTentatives;

    @Column(name = "utilise", nullable = false)
    private boolean utilise;

    @Column(name = "id_etudiant", nullable = false)
    private Long idEtudiant;

    @Column(name = "id_demande", nullable = false)
    private Long idDemande;

    public CodeSuivi() {}

    public String getEmpreinteCode() {
        return empreinteCode;
    }

    public LocalDateTime getDateEnvoi() {
        return dateEnvoi;
    }

    public LocalDateTime getDateExpiration() {
        return dateExpiration;
    }

    public int getNbTentatives() {
        return nbTentatives;
    }

    public boolean isUtilise() {
        return utilise;
    }

    public void setEmpreinteCode(String valeur) {
        this.empreinteCode = valeur;
    }

    public void setDateEnvoi(LocalDateTime valeur) {
        this.dateEnvoi = valeur;
    }

    public void setDateExpiration(LocalDateTime valeur) {
        this.dateExpiration = valeur;
    }

    public void setNbTentatives(int valeur) {
        this.nbTentatives = valeur;
    }

    public void setUtilise(boolean valeur) {
        this.utilise = valeur;
    }

    public void setIdEtudiant(Long valeur) {
        this.idEtudiant = valeur;
    }

    public void setIdDemande(Long valeur) {
        this.idDemande = valeur;
    }
}
