
package ma.universite.gestion_scolarite.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "demande")
public class Demande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_demande")
    private Long idDemande;

    @Column(name = "reference_suivi", nullable = false, unique = true)
    private String referenceSuivi;

    @Column(name = "date_soumission", nullable = false)
    private LocalDateTime dateSoumission;

    @Enumerated(EnumType.STRING)
    @Column(name = "etat", nullable = false)
    private EtatDemande etat;

    @Column(name = "id_etudiant", nullable = false)
    private Long idEtudiant;

    @Column(name = "id_type_document", nullable = false)
    private Long idTypeDocument;
    @Column(name = "motif_refus")
    private String motifRefus;
    public Demande() {}

    public Long getIdDemande() {
        return idDemande;
    }

    public String getReferenceSuivi() {
        return referenceSuivi;
    }

    public EtatDemande getEtat() {
        return etat;
    }

    public void setReferenceSuivi(String referenceSuivi) {
        this.referenceSuivi = referenceSuivi;
    }

    public void setDateSoumission(LocalDateTime dateSoumission) {
        this.dateSoumission = dateSoumission;
    }

    public void setEtat(EtatDemande etat) {
        this.etat = etat;
    }

    public void setIdEtudiant(Long idEtudiant) {
        this.idEtudiant = idEtudiant;
    }

    public void setIdTypeDocument(Long idTypeDocument) {
        this.idTypeDocument = idTypeDocument;
    }
    public Long getIdEtudiant() {
        return idEtudiant;
    }

    public LocalDateTime getDateSoumission() {
        return dateSoumission;
    }

    public String getMotifRefus() {
        return motifRefus;
    }
}
