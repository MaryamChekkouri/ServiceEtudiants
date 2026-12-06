package ma.universite.gestion_scolarite.repository;

import java.util.List;
import java.util.Optional;

import ma.universite.gestion_scolarite.entity.Service;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceRepository extends JpaRepository<Service, Long> {

    List<Service> findAllByOrderByNomAsc();

    /** Retourne le service dont ce gestionnaire est responsable, s'il y en a un. */
    Optional<Service> findByAdminId(Long idAdmin);
}