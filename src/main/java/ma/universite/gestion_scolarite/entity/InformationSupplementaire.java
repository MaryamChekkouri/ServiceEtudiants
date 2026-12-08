
package ma.universite.gestion_scolarite.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "information_supplementaire")
public class InformationSupplementaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_information")
    private Long idInformation;

    @Column(name = "nom_champ", nullable = false)
    private String nomChamp;

    @Column(name = "valeur", nullable = false, columnDefinition = "TEXT")
    private String valeur;

    @Column(name = "id_demande", nullable = false)
    private Long idDemande;

    public InformationSupplementaire() {}

    public void setNomChamp(String nomChamp) {
        this.nomChamp = nomChamp;
    }

    public void setValeur(String valeur) {
        this.valeur = valeur;
    }

    public void setIdDemande(Long idDemande) {
        this.idDemande = idDemande;
    }
}
