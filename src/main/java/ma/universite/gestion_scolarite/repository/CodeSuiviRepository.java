
package ma.universite.gestion_scolarite.repository;

import ma.universite.gestion_scolarite.entity.CodeSuivi;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CodeSuiviRepository
        extends JpaRepository<CodeSuivi, Long> {

    Optional<CodeSuivi> findTopByIdDemandeOrderByDateEnvoiDesc(
            Long idDemande
    );
}
