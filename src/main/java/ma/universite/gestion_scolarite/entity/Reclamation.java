
package ma.universite.gestion_scolarite.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "reclamation")
public class Reclamation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reclamation")
    private Long idReclamation;

    @Enumerated(EnumType.STRING)
    @Column(name = "motif", nullable = false)
    private MotifReclamation motif;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false)
    private StatutReclamation statut;

    @Column(name = "reponse", columnDefinition = "TEXT")
    private String reponse;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Column(name = "date_reponse")
    private LocalDateTime dateReponse;

    @Column(name = "id_demande", nullable = false)
    private Long idDemande;

    @Column(name = "id_admin")
    private Long idAdmin;

    public Reclamation() {}

    public Long getIdReclamation() {
        return idReclamation;
    }

    public MotifReclamation getMotif() {
        return motif;
    }

    public String getMessage() {
        return message;
    }

    public StatutReclamation getStatut() {
        return statut;
    }

    public String getReponse() {
        return reponse;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public Long getIdDemande() {
        return idDemande;
    }

    public void setMotif(MotifReclamation motif) {
        this.motif = motif;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setStatut(StatutReclamation statut) {
        this.statut = statut;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public void setIdDemande(Long idDemande) {
        this.idDemande = idDemande;
    }
}
