
package ma.universite.gestion_scolarite.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "demande")
public class Demande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_demande")
    private Long id;

    @Column(name = "reference_suivi", nullable = false, unique = true, length = 40)
    private String referenceSuivi;

    @Column(name = "date_soumission", nullable = false)
    private LocalDateTime dateSoumission;

    @Enumerated(EnumType.STRING)
    @Column(name = "etat", nullable = false)
    private EtatDemande etat;

    @Column(name = "motif_refus", columnDefinition = "TEXT")
    private String motifRefus;

    @Column(name = "date_decision")
    private LocalDateTime dateDecision;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_etudiant", nullable = false)
    private Etudiant etudiant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_type_document", nullable = false)
    private TypeDocument typeDocument;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_admin")
    private Administrateur administrateur;

    @Column(name = "email_envoye", nullable = false)
    private boolean emailEnvoye = false;

    @Column(name = "erreur_email", columnDefinition = "TEXT")
    private String erreurEmail;

    public Demande() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReferenceSuivi() { return referenceSuivi; }
    public void setReferenceSuivi(String referenceSuivi) {
        this.referenceSuivi = referenceSuivi;
    }

    public LocalDateTime getDateSoumission() { return dateSoumission; }
    public void setDateSoumission(LocalDateTime dateSoumission) {
        this.dateSoumission = dateSoumission;
    }

    public EtatDemande getEtat() { return etat; }
    public void setEtat(EtatDemande etat) { this.etat = etat; }

    public String getMotifRefus() { return motifRefus; }
    public void setMotifRefus(String motifRefus) {
        this.motifRefus = motifRefus;
    }

    public LocalDateTime getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDateTime dateDecision) {
        this.dateDecision = dateDecision;
    }
    @Column(name = "chemin_pdf", length = 255)
    private String cheminPdf;


    public Etudiant getEtudiant() { return etudiant; }
    public void setEtudiant(Etudiant etudiant) { this.etudiant = etudiant; }

    public TypeDocument getTypeDocument() { return typeDocument; }
    public void setTypeDocument(TypeDocument typeDocument) {
        this.typeDocument = typeDocument;
    }

    public Administrateur getAdministrateur() { return administrateur; }
    public void setAdministrateur(Administrateur administrateur) {
        this.administrateur = administrateur;
    }
    public String getCheminPdf() {
        return cheminPdf;
    }

    public void setCheminPdf(String cheminPdf) {
        this.cheminPdf = cheminPdf;
    }
    public boolean isEmailEnvoye() {
        return emailEnvoye;
    }

    public void setEmailEnvoye(boolean emailEnvoye) {
        this.emailEnvoye = emailEnvoye;
    }

    public String getErreurEmail() {
        return erreurEmail;
    }

    public void setErreurEmail(String erreurEmail) {
        this.erreurEmail = erreurEmail;
    }
}
