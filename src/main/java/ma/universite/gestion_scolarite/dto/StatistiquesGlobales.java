package ma.universite.gestion_scolarite.dto;

import java.util.List;

public record StatistiquesGlobales(
        long total,
        long enAttente,
        long acceptees,
        long refusees,
        long reclamationsEnAttente,
        List<ParService> parService,
        List<DemandeRecente> dernieres) {

    public record ParService(String service, long total, long enAttente, long acceptees, long refusees) {
    }

    public record DemandeRecente(String reference, String etudiant, String document,
                                 String service, String etat, String date) {
    }
}