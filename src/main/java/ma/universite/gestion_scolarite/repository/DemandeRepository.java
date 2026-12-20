
package ma.universite.gestion_scolarite.repository;

import java.util.List;
import java.util.Optional;
import ma.universite.gestion_scolarite.entity.EtatDemande;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import java.time.LocalDateTime;
import java.util.Collection;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

public interface DemandeRepository extends JpaRepository<Demande, Long> {

    // Recherche du suivi étudiant avec chargement explicite du propriétaire.
    @EntityGraph(attributePaths = "etudiant")
    Optional<Demande> findByReferenceSuivi(String referenceSuivi);

    List<Demande> findByTypeDocument_Service_NomOrderByDateSoumissionDesc(
            String nomService
    );

    Optional<Demande> findByIdAndTypeDocument_Service_Nom(
            Long id,
            String nomService
    );

    long countByEtat(EtatDemande etat);


    long countByTypeDocument_Service_Nom(String nomService);

    long countByTypeDocument_Service_NomAndEtat(
            String nomService,
            EtatDemande etat
    );

    @Query("""
            SELECT d FROM Demande d
            JOIN FETCH d.etudiant e
            JOIN FETCH d.typeDocument t
            WHERE t.service.nom = :nomService
              AND d.etat IN :etats
              AND (:type = '' OR t.libelle = :type)
              AND d.dateSoumission >= :debut
              AND d.dateSoumission < :fin
              AND (:recherche = ''
                   OR e.numeroApogee = :recherche
                   OR LOWER(e.email) LIKE LOWER(CONCAT('%', :recherche, '%')))
            ORDER BY d.dateSoumission DESC
            """)
    List<Demande> rechercher(
            @Param("nomService") String nomService,
            @Param("etats") Collection<EtatDemande> etats,
            @Param("type") String type,
            @Param("debut") LocalDateTime debut,
            @Param("fin") LocalDateTime fin,
            @Param("recherche") String recherche
    );

    @EntityGraph(attributePaths = "typeDocument")
    List<Demande> findByEtudiant_IdOrderByDateSoumissionDesc(
            Long idEtudiant
    );

    boolean existsByIdAndEtudiant_Id(
            Long idDemande,
            Long idEtudiant
    );


}
