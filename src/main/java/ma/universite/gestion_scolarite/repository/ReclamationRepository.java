package ma.universite.gestion_scolarite.repository;

import java.util.List;
import java.util.Optional;
import ma.universite.gestion_scolarite.entity.Reclamation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReclamationRepository extends JpaRepository<Reclamation, Long> {

    List<Reclamation> findByDemande_TypeDocument_Service_NomOrderByDateCreationDesc(String nomService);

    Optional<Reclamation> findByIdAndDemande_TypeDocument_Service_Nom(Long id, String nomService);
}