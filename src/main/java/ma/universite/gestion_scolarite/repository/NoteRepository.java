package ma.universite.gestion_scolarite.repository;

import java.util.List;

import ma.universite.gestion_scolarite.entity.Note;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoteRepository extends JpaRepository<Note, Long> {
    List<Note> findByEtudiant_IdAndSemestreOrderByModuleAsc(Long idEtudiant, String semestre);
}
