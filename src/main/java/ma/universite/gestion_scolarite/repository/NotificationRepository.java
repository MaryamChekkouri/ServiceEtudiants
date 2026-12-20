package ma.universite.gestion_scolarite.repository;

import java.util.Optional;
import ma.universite.gestion_scolarite.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Optional<Notification> findFirstByReclamation_IdOrderByIdDesc(Long idReclamation);
}