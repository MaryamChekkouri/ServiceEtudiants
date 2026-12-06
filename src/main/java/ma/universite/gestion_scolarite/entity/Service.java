package ma.universite.gestion_scolarite.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "service")
public class Service {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_service")
    private Long id;

    @Column(name = "nom_service", nullable = false, unique = true, length = 100)
    private String nom;

    /** Gestionnaire responsable du service (peut etre null tant qu'aucun n'est affecte). */
    @OneToOne
    @JoinColumn(name = "id_admin", unique = true)
    private Administrateur admin;

    public Service() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public Administrateur getAdmin() { return admin; }
    public void setAdmin(Administrateur admin) { this.admin = admin; }
}