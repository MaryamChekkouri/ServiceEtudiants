
package ma.universite.gestion_scolarite.repository;

import ma.universite.gestion_scolarite.entity.Etudiant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EtudiantRepository
        extends JpaRepository<Etudiant, Long> {

    Optional<Etudiant> findByEmailAndNumeroApogeeAndCin(
            String email,
            String numeroApogee,
            String cin
    );
}
