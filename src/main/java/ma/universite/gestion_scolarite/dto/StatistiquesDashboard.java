package ma.universite.gestion_scolarite.dto;

import java.util.List;

/**
 * Données d'un tableau de bord (global ou d'un service).
 * "groupes" = les services (admin général) ou les types de document (gestionnaire).
 */
public record StatistiquesDashboard(
        // Demandes
        long total,
        long enAttente,
        long acceptees,
        long refusees,
        int tauxTraitement,
        List<String> joursLabels,
        List<Long> joursValeurs,
        List<String> groupesLabels,
        List<Long> groupesEnAttente,
        List<Long> groupesAcceptees,
        List<Long> groupesRefusees,
        // Réclamations
        long reclamationsTotal,
        long reclamationsATraiter,
        long reclamationsEnAttente,
        long reclamationsEnCours,
        long reclamationsTraitees,
        long reclamationsRetard,
        long reclamationsRefus,
        List<Long> groupesReclamations) {
}