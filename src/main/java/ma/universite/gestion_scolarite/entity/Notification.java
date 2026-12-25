package ma.universite.gestion_scolarite.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_notification")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private TypeNotification type;

    @Column(name = "destinataire", nullable = false)
    private String destinataire;

    @Column(name = "objet", nullable = false)
    private String objet;

    @Column(name = "contenu", nullable = false, columnDefinition = "TEXT")
    private String contenu;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut_envoi", nullable = false)
    private StatutEnvoi statutEnvoi = StatutEnvoi.ECHEC;

    @Column(name = "tentatives_envoi", nullable = false)
    private int tentativesEnvoi = 0;

    @Column(name = "erreur", columnDefinition = "TEXT")
    private String erreur;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation = LocalDateTime.now();

    @Column(name = "date_envoi")
    private LocalDateTime dateEnvoi;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_reclamation")
    private Reclamation reclamation;

    public Notification() { }

    public Notification(TypeNotification type, String destinataire, String objet,
                        String contenu, Reclamation reclamation) {
        this.type = type;
        this.destinataire = destinataire;
        this.objet = objet;
        this.contenu = contenu;
        this.reclamation = reclamation;
    }

    public String getDestinataire() { return destinataire; }
    public String getObjet() { return objet; }
    public String getContenu() { return contenu; }
    public StatutEnvoi getStatutEnvoi() { return statutEnvoi; }
    public void setStatutEnvoi(StatutEnvoi statutEnvoi) { this.statutEnvoi = statutEnvoi; }
    public int getTentativesEnvoi() { return tentativesEnvoi; }
    public void setTentativesEnvoi(int tentativesEnvoi) { this.tentativesEnvoi = tentativesEnvoi; }
    public void setErreur(String erreur) { this.erreur = erreur; }
    public void setDateEnvoi(LocalDateTime dateEnvoi) { this.dateEnvoi = dateEnvoi; }
    public Reclamation getReclamation() { return reclamation; }
}