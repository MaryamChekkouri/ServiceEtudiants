
package ma.universite.gestion_scolarite.repository;
import java.util.Optional;
import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.Demande;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DemandeRepository
        extends JpaRepository<Demande, Long> {
    Optional<Demande> findByReferenceSuivi(String referenceSuivi);
}
