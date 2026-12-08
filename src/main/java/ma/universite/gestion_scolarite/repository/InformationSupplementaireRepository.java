
package ma.universite.gestion_scolarite.repository;

import ma.universite.gestion_scolarite.entity.InformationSupplementaire;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InformationSupplementaireRepository
        extends JpaRepository<InformationSupplementaire, Long> {
}
