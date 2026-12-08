
package ma.universite.gestion_scolarite.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "information_supplementaire")
public class InformationSupplementaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_information")
    private Long id;

    @Column(name = "nom_champ", nullable = false, length = 100)
    private String nomChamp;

    @Column(name = "valeur", nullable = false, columnDefinition = "TEXT")
    private String valeur;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_demande", nullable = false)
    private Demande demande;

    public InformationSupplementaire() {
    }

    public InformationSupplementaire(String nomChamp, String valeur, Demande demande) {
        this.nomChamp = nomChamp;
        this.valeur = valeur;
        this.demande = demande;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNomChamp() { return nomChamp; }
    public void setNomChamp(String nomChamp) { this.nomChamp = nomChamp; }

    public String getValeur() { return valeur; }
    public void setValeur(String valeur) { this.valeur = valeur; }

    public Demande getDemande() { return demande; }
    public void setDemande(Demande demande) { this.demande = demande; }
}
