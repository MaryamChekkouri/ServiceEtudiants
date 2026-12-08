
package ma.universite.gestion_scolarite.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "etudiant")
public class Etudiant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_etudiant")
    private Long idEtudiant;

    @Column(name = "nom")
    private String nom;

    @Column(name = "prenom")
    private String prenom;

    @Column(name = "email")
    private String email;

    @Column(name = "numero_apogee")
    private String numeroApogee;

    @Column(name = "cin")
    private String cin;

    public Etudiant() {
    }

    public Long getIdEtudiant() {
        return idEtudiant;
    }

    public String getNom() {
        return nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public String getEmail() {
        return email;
    }

    public String getNumeroApogee() {
        return numeroApogee;
    }

    public String getCin() {
        return cin;
    }
}
