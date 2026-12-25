package ma.universite.gestion_scolarite.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import ma.universite.gestion_scolarite.dto.StatistiquesDashboard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Statistiques des tableaux de bord : globales (admin général) ou limitées à un service. */
@Service
public class StatistiquesService {

    private static final int NB_JOURS = 14;
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM");

    private static final String DEMANDES_DU_SERVICE = """
            FROM demande d
            JOIN type_document t ON t.id_type_document = d.id_type_document
            JOIN service s ON s.id_service = t.id_service
            WHERE 1 = 1
            """;

    private static final String RECLAMATIONS_DU_SERVICE = """
            FROM reclamation r
            JOIN demande d ON d.id_demande = r.id_demande
            JOIN type_document t ON t.id_type_document = d.id_type_document
            JOIN service s ON s.id_service = t.id_service
            WHERE 1 = 1
            """;

    // DISTINCT : une demande avec plusieurs réclamations ne doit être comptée qu'une fois.
    private static final String CUMULS = """
            COUNT(DISTINCT d.id_demande),
            COUNT(DISTINCT CASE WHEN d.etat = 'EN_ATTENTE' THEN d.id_demande END),
            COUNT(DISTINCT CASE WHEN d.etat = 'ACCEPTEE' THEN d.id_demande END),
            COUNT(DISTINCT CASE WHEN d.etat = 'REFUSEE' THEN d.id_demande END),
            COUNT(DISTINCT r.id_reclamation)
            """;

    @PersistenceContext
    private EntityManager em;

    /** Admin général : tous les services. */
    @Transactional(readOnly = true)
    public StatistiquesDashboard globales() {
        return calculer(null);
    }

    /** Gestionnaire : uniquement son service (nom exact du service en base). */
    @Transactional(readOnly = true)
    public StatistiquesDashboard pourService(String nomService) {
        return calculer(nomService);
    }

    private StatistiquesDashboard calculer(String service) {
        String filtre = service == null ? "" : " AND s.nom_service = :service ";

        // ----- Demandes par état -----
        Map<String, Long> etats = compter(
                "SELECT d.etat, COUNT(*) " + DEMANDES_DU_SERVICE + filtre + " GROUP BY d.etat",
                service);
        long enAttente = etats.getOrDefault("EN_ATTENTE", 0L);
        long acceptees = etats.getOrDefault("ACCEPTEE", 0L);
        long refusees = etats.getOrDefault("REFUSEE", 0L);
        long total = enAttente + acceptees + refusees;
        int taux = total == 0 ? 0 : (int) Math.round((acceptees + refusees) * 100.0 / total);

        // ----- Réclamations par statut et par motif -----
        Map<String, Long> statuts = compter(
                "SELECT r.statut, COUNT(*) " + RECLAMATIONS_DU_SERVICE + filtre + " GROUP BY r.statut",
                service);
        long rEnAttente = statuts.getOrDefault("EN_ATTENTE", 0L);
        long rEnCours = statuts.getOrDefault("EN_COURS", 0L);
        long rTraitees = statuts.getOrDefault("TRAITEE", 0L);
        long rTotal = rEnAttente + rEnCours + rTraitees;

        Map<String, Long> motifs = compter(
                "SELECT r.motif, COUNT(*) " + RECLAMATIONS_DU_SERVICE + filtre + " GROUP BY r.motif",
                service);

        // ----- Évolution sur les NB_JOURS derniers jours (les jours sans demande valent 0) -----
        LocalDate debut = LocalDate.now().minusDays(NB_JOURS - 1L);
        Query q = em.createNativeQuery(
                "SELECT CAST(d.date_soumission AS DATE), COUNT(*) " + DEMANDES_DU_SERVICE + filtre
                        + " AND d.date_soumission >= :debut GROUP BY CAST(d.date_soumission AS DATE)");
        q.setParameter("debut", debut.atStartOfDay());
        if (service != null) {
            q.setParameter("service", service);
        }
        Map<LocalDate, Long> parJour = new HashMap<>();
        for (Object[] l : lignes(q)) {
            parJour.put(LocalDate.parse(String.valueOf(l[0]).substring(0, 10)), ((Number) l[1]).longValue());
        }
        List<String> joursLabels = new ArrayList<>();
        List<Long> joursValeurs = new ArrayList<>();
        for (int i = 0; i < NB_JOURS; i++) {
            LocalDate jour = debut.plusDays(i);
            joursLabels.add(jour.format(JOUR));
            joursValeurs.add(parJour.getOrDefault(jour, 0L));
        }

        // ----- Répartition : par service (admin général) ou par type de document (gestionnaire) -----
        String sqlGroupes;
        if (service == null) {
            sqlGroupes = "SELECT s.nom_service, " + CUMULS + """
                    FROM service s
                    LEFT JOIN type_document t ON t.id_service = s.id_service
                    LEFT JOIN demande d ON d.id_type_document = t.id_type_document
                    LEFT JOIN reclamation r ON r.id_demande = d.id_demande
                    GROUP BY s.id_service, s.nom_service
                    ORDER BY s.nom_service
                    """;
        } else {
            sqlGroupes = "SELECT t.libelle, " + CUMULS + """
                    FROM type_document t
                    JOIN service s ON s.id_service = t.id_service
                    LEFT JOIN demande d ON d.id_type_document = t.id_type_document
                    LEFT JOIN reclamation r ON r.id_demande = d.id_demande
                    WHERE s.nom_service = :service
                    GROUP BY t.id_type_document, t.libelle
                    ORDER BY t.libelle
                    """;
        }
        Query g = em.createNativeQuery(sqlGroupes);
        if (service != null) {
            g.setParameter("service", service);
        }
        List<String> labels = new ArrayList<>();
        List<Long> gAttente = new ArrayList<>();
        List<Long> gAcceptees = new ArrayList<>();
        List<Long> gRefusees = new ArrayList<>();
        List<Long> gReclamations = new ArrayList<>();
        for (Object[] l : lignes(g)) {
            labels.add(String.valueOf(l[0]));
            gAttente.add(((Number) l[2]).longValue());
            gAcceptees.add(((Number) l[3]).longValue());
            gRefusees.add(((Number) l[4]).longValue());
            gReclamations.add(((Number) l[5]).longValue());
        }

        return new StatistiquesDashboard(
                total, enAttente, acceptees, refusees, taux,
                joursLabels, joursValeurs,
                labels, gAttente, gAcceptees, gRefusees,
                rTotal, rEnAttente + rEnCours, rEnAttente, rEnCours, rTraitees,
                motifs.getOrDefault("RETARD", 0L), motifs.getOrDefault("REFUS", 0L),
                gReclamations);
    }

    private Map<String, Long> compter(String sql, String service) {
        Query q = em.createNativeQuery(sql);
        if (service != null) {
            q.setParameter("service", service);
        }
        Map<String, Long> resultat = new HashMap<>();
        for (Object[] l : lignes(q)) {
            resultat.put(String.valueOf(l[0]), ((Number) l[1]).longValue());
        }
        return resultat;
    }

    @SuppressWarnings("unchecked")
    private List<Object[]> lignes(Query q) {
        return q.getResultList();
    }
}