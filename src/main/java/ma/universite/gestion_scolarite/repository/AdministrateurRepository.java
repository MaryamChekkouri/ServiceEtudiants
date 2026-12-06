package ma.universite.gestion_scolarite.repository;

import java.util.List;
import java.util.Optional;

import ma.universite.gestion_scolarite.entity.Administrateur;
import ma.universite.gestion_scolarite.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdministrateurRepository extends JpaRepository<Administrateur, Long> {

    Optional<Administrateur> findByIdentifiant(String identifiant);

    boolean existsByRole(Role role);

    List<Administrateur> findByRoleOrderByIdentifiantAsc(Role role);
}