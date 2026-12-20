
package ma.universite.gestion_scolarite.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "piece_jointe")
public class PieceJointe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_piece")
    private Long id;

    @Column(name = "categorie", length = 100)
    private String categorie;

    @Column(name = "nom_fichier", nullable = false, length = 255)
    private String nomFichier;

    @Column(name = "chemin_stockage", nullable = false, length = 500)
    private String cheminStockage;

    @Column(name = "type_mime", length = 150)
    private String typeMime;

    @Column(name = "date_depot", nullable = false)
    private LocalDateTime dateDepot;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande", nullable = false)
    private Demande demande;

    public PieceJointe() {
    }

    public PieceJointe(String categorie, String nomFichier,
                       String cheminStockage, String typeMime,
                       LocalDateTime dateDepot, Demande demande) {
        this.categorie = categorie;
        this.nomFichier = nomFichier;
        this.cheminStockage = cheminStockage;
        this.typeMime = typeMime;
        this.dateDepot = dateDepot;
        this.demande = demande;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }

    public String getNomFichier() { return nomFichier; }
    public void setNomFichier(String nomFichier) { this.nomFichier = nomFichier; }

    public String getCheminStockage() { return cheminStockage; }
    public void setCheminStockage(String cheminStockage) {
        this.cheminStockage = cheminStockage;
    }

    public String getTypeMime() { return typeMime; }
    public void setTypeMime(String typeMime) { this.typeMime = typeMime; }

    public LocalDateTime getDateDepot() { return dateDepot; }
    public void setDateDepot(LocalDateTime dateDepot) { this.dateDepot = dateDepot; }

    public Demande getDemande() { return demande; }
    public void setDemande(Demande demande) { this.demande = demande; }
}
