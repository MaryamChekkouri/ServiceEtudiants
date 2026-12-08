
package ma.universite.gestion_scolarite.repository;

import ma.universite.gestion_scolarite.entity.Reclamation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReclamationRepository
        extends JpaRepository<Reclamation, Long> {

    List<Reclamation> findAllByIdDemandeOrderByDateCreationDesc(
            Long idDemande
    );
}
