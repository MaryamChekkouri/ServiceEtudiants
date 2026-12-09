
package ma.universite.gestion_scolarite.repository;

import ma.universite.gestion_scolarite.entity.TypeDocument;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TypeDocumentRepository
        extends JpaRepository<TypeDocument, Long> {
}
