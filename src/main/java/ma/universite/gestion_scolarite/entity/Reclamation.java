package ma.universite.gestion_scolarite.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "reclamation")
public class Reclamation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reclamation")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "motif", nullable = false)
    private MotifReclamation motif;

    @Column(name = "message", nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false)
    private StatutReclamation statut = StatutReclamation.EN_ATTENTE;

    @Column(name = "reponse", columnDefinition = "TEXT")
    private String reponse;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation = LocalDateTime.now();

    @Column(name = "date_reponse")
    private LocalDateTime dateReponse;

    // Preuve envoyée par l'étudiant (déjà présente dans le schéma de main).
    @Column(name = "preuve_nom", length = 255)
    private String preuveNom;
    @Column(name = "preuve_fichier", length = 100)
    private String preuveFichier;
    @Column(name = "preuve_type", length = 50)
    private String preuveType;

    // Pièce facultative jointe à la réponse du gestionnaire.
    @Column(name = "reponse_piece_nom", length = 255)
    private String pieceReponseNom;
    @Column(name = "reponse_piece_fichier", length = 100)
    private String pieceReponseFichier;
    @Column(name = "reponse_piece_type", length = 50)
    private String pieceReponseType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande", nullable = false)
    private Demande demande;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_admin")
    private Administrateur administrateur;

    public Reclamation() { }

    public Long getId() { return id; }
    public MotifReclamation getMotif() { return motif; }
    public void setMotif(MotifReclamation motif) { this.motif = motif; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public StatutReclamation getStatut() { return statut; }
    public void setStatut(StatutReclamation statut) { this.statut = statut; }
    public String getReponse() { return reponse; }
    public void setReponse(String reponse) { this.reponse = reponse; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public LocalDateTime getDateReponse() { return dateReponse; }
    public void setDateReponse(LocalDateTime dateReponse) { this.dateReponse = dateReponse; }
    public Demande getDemande() { return demande; }
    public void setDemande(Demande demande) { this.demande = demande; }
    public Administrateur getAdministrateur() { return administrateur; }
    public void setAdministrateur(Administrateur administrateur) { this.administrateur = administrateur; }
    public String getPreuveNom() { return preuveNom; }
    public String getPreuveFichier() { return preuveFichier; }
    public String getPreuveType() { return preuveType; }
    public void setPreuve(String nom, String fichier, String type) {
        this.preuveNom = nom; this.preuveFichier = fichier; this.preuveType = type;
    }
    public String getPieceReponseNom() { return pieceReponseNom; }
    public String getPieceReponseFichier() { return pieceReponseFichier; }
    public String getPieceReponseType() { return pieceReponseType; }
    public void setPieceReponse(String nom, String fichier, String type) {
        this.pieceReponseNom = nom; this.pieceReponseFichier = fichier; this.pieceReponseType = type;
    }
}