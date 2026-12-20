package ma.universite.gestion_scolarite.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "note")
public class Note {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_note")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_etudiant", nullable = false)
    private Etudiant etudiant;

    @Column(name = "semestre", nullable = false, length = 2)
    private String semestre;

    @Column(name = "module", nullable = false, length = 100)
    private String module;

    @Column(name = "valeur", nullable = false, precision = 4, scale = 2)
    private BigDecimal valeur;

    public Note() {
    }

    public Note(Etudiant etudiant, String semestre, String module, BigDecimal valeur) {
        this.etudiant = etudiant;
        this.semestre = semestre;
        this.module = module;
        this.valeur = valeur;
    }

    public String getModule() { return module; }
    public BigDecimal getValeur() { return valeur; }
}
