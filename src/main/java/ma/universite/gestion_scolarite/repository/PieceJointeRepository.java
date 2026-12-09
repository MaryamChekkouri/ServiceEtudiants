
package ma.universite.gestion_scolarite.repository;

import java.util.List;

import ma.universite.gestion_scolarite.entity.PieceJointe;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PieceJointeRepository extends JpaRepository<PieceJointe, Long> {

    List<PieceJointe> findByDemande_Id(Long idDemande);
}
