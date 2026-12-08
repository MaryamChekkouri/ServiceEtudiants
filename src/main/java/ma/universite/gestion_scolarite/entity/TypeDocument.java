
package ma.universite.gestion_scolarite.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "type_document")
public class TypeDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_type_document")
    private Long idTypeDocument;

    @Column(name = "libelle")
    private String libelle;

    @Column(name = "id_service")
    private Long idService;

    public TypeDocument() {}

    public Long getIdTypeDocument() {
        return idTypeDocument;
    }

    public String getLibelle() {
        return libelle;
    }

    public Long getIdService() {
        return idService;
    }
}
