package ma.universite.gestion_scolarite.service;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.universite.gestion_scolarite.dto.StatistiquesGlobales;
import ma.universite.gestion_scolarite.dto.StatistiquesGlobales.DemandeRecente;
import ma.universite.gestion_scolarite.dto.StatistiquesGlobales.ParService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StatistiquesService {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @PersistenceContext
    private EntityManager em;

    @Transactional(readOnly = true)
    public StatistiquesGlobales calculer() {
        Map<String, Long> parEtat = compterParEtat();
        long enAttente = parEtat.getOrDefault("EN_ATTENTE", 0L);
        long acceptees = parEtat.getOrDefault("ACCEPTEE", 0L);
        long refusees = parEtat.getOrDefault("REFUSEE", 0L);

        Number reclamations = (Number) em
                .createNativeQuery("SELECT COUNT(*) FROM reclamation WHERE statut = 'EN_ATTENTE'")
                .getSingleResult();

        return new StatistiquesGlobales(
                enAttente + acceptees + refusees,
                enAttente,
                acceptees,
                refusees,
                reclamations.longValue(),
                statistiquesParService(),
                dernieresDemandes());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Long> compterParEtat() {
        List<Object[]> lignes = em
                .createNativeQuery("SELECT etat, COUNT(*) FROM demande GROUP BY etat")
                .getResultList();
        Map<String, Long> resultat = new HashMap<>();
        for (Object[] l : lignes) {
            resultat.put(String.valueOf(l[0]), ((Number) l[1]).longValue());
        }
        return resultat;
    }

    @SuppressWarnings("unchecked")
    private List<ParService> statistiquesParService() {
        String sql = """
                SELECT s.nom_service,
                       COUNT(d.id_demande),
                       COALESCE(SUM(CASE WHEN d.etat = 'EN_ATTENTE' THEN 1 ELSE 0 END), 0),
                       COALESCE(SUM(CASE WHEN d.etat = 'ACCEPTEE' THEN 1 ELSE 0 END), 0),
                       COALESCE(SUM(CASE WHEN d.etat = 'REFUSEE' THEN 1 ELSE 0 END), 0)
                FROM service s
                LEFT JOIN type_document t ON t.id_service = s.id_service
                LEFT JOIN demande d ON d.id_type_document = t.id_type_document
                GROUP BY s.id_service, s.nom_service
                ORDER BY s.nom_service
                """;
        List<Object[]> lignes = em.createNativeQuery(sql).getResultList();
        return lignes.stream()
                .map(l -> new ParService(
                        String.valueOf(l[0]),
                        ((Number) l[1]).longValue(),
                        ((Number) l[2]).longValue(),
                        ((Number) l[3]).longValue(),
                        ((Number) l[4]).longValue()))
                .toList();
    }

    @SuppressWarnings("unchecked")
    private List<DemandeRecente> dernieresDemandes() {
        String sql = """
                SELECT d.reference_suivi,
                       CONCAT(e.prenom, ' ', e.nom),
                       t.libelle,
                       s.nom_service,
                       d.etat,
                       d.date_soumission
                FROM demande d
                JOIN etudiant e ON e.id_etudiant = d.id_etudiant
                JOIN type_document t ON t.id_type_document = d.id_type_document
                JOIN service s ON s.id_service = t.id_service
                ORDER BY d.date_soumission DESC
                LIMIT 10
                """;
        List<Object[]> lignes = em.createNativeQuery(sql).getResultList();
        return lignes.stream()
                .map(l -> new DemandeRecente(
                        String.valueOf(l[0]),
                        String.valueOf(l[1]),
                        String.valueOf(l[2]),
                        String.valueOf(l[3]),
                        String.valueOf(l[4]),
                        formater(l[5])))
                .toList();
    }

    private String formater(Object date) {
        if (date instanceof Timestamp t) {
            return t.toLocalDateTime().format(FORMAT);
        }
        if (date instanceof LocalDateTime d) {
            return d.format(FORMAT);
        }
        return String.valueOf(date);
    }
}