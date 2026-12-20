
package ma.universite.gestion_scolarite.repository;

import java.util.List;

import ma.universite.gestion_scolarite.entity.InformationSupplementaire;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InformationSupplementaireRepository
        extends JpaRepository<InformationSupplementaire, Long> {

    List<InformationSupplementaire> findByDemande_Id(Long idDemande);
}
