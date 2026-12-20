package ma.universite.gestion_scolarite.service;

import java.util.List;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import ma.universite.gestion_scolarite.dto.ConsultationAdminDto.DemandeLigne;
import ma.universite.gestion_scolarite.dto.ConsultationAdminDto.ReclamationLigne;
import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.entity.Reclamation;
import ma.universite.gestion_scolarite.entity.StatutReclamation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Listes en lecture seule pour l'administrateur général (tous les services, filtre optionnel). */
@Service
public class ConsultationAdminService {

    @PersistenceContext
    private EntityManager em;

    @Transactional(readOnly = true)
    public List<DemandeLigne> demandes(Long idService, EtatDemande etat) {
        StringBuilder jpql = new StringBuilder("""
                SELECT d FROM Demande d
                JOIN FETCH d.etudiant e
                JOIN FETCH d.typeDocument t
                JOIN FETCH t.service s
                WHERE 1 = 1
                """);
        if (idService != null) {
            jpql.append(" AND s.id = :service");
        }
        if (etat != null) {
            jpql.append(" AND d.etat = :etat");
        }
        jpql.append(" ORDER BY d.dateSoumission DESC");

        TypedQuery<Demande> q = em.createQuery(jpql.toString(), Demande.class);
        if (idService != null) {
            q.setParameter("service", idService);
        }
        if (etat != null) {
            q.setParameter("etat", etat);
        }

        return q.getResultList().stream()
                .map(d -> new DemandeLigne(
                        d.getReferenceSuivi(),
                        d.getEtudiant().getPrenom() + " " + d.getEtudiant().getNom(),
                        d.getEtudiant().getNumeroApogee(),
                        d.getEtudiant().getEmail(),
                        d.getTypeDocument().getLibelle(),
                        d.getTypeDocument().getService().getNom(),
                        d.getDateSoumission(),
                        d.getEtat().name(),
                        d.getDateDecision(),
                        d.getMotifRefus()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReclamationLigne> reclamations(Long idService, StatutReclamation statut) {
        StringBuilder jpql = new StringBuilder("""
                SELECT r FROM Reclamation r
                JOIN FETCH r.demande d
                JOIN FETCH d.etudiant e
                JOIN FETCH d.typeDocument t
                JOIN FETCH t.service s
                WHERE 1 = 1
                """);
        if (idService != null) {
            jpql.append(" AND s.id = :service");
        }
        if (statut != null) {
            jpql.append(" AND r.statut = :statut");
        }
        jpql.append(" ORDER BY r.dateCreation DESC");

        TypedQuery<Reclamation> q = em.createQuery(jpql.toString(), Reclamation.class);
        if (idService != null) {
            q.setParameter("service", idService);
        }
        if (statut != null) {
            q.setParameter("statut", statut);
        }

        return q.getResultList().stream()
                .map(r -> new ReclamationLigne(
                        r.getId(),
                        r.getDemande().getReferenceSuivi(),
                        r.getDemande().getEtudiant().getPrenom() + " " + r.getDemande().getEtudiant().getNom(),
                        r.getDemande().getEtudiant().getNumeroApogee(),
                        r.getDemande().getTypeDocument().getLibelle(),
                        r.getDemande().getTypeDocument().getService().getNom(),
                        r.getMotif().name(),
                        r.getMessage(),
                        r.getStatut().name(),
                        r.getDateCreation(),
                        r.getReponse(),
                        r.getDateReponse(),
                        r.getPreuveNom()))
                .toList();
    }
}