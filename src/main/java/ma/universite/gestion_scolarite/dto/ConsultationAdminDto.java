package ma.universite.gestion_scolarite.dto;

import java.time.LocalDateTime;

/** Lignes affichées dans les listes en lecture seule de l'administrateur général. */
public final class ConsultationAdminDto {

    private ConsultationAdminDto() {
    }

    public record DemandeLigne(
            Long id,
            String reference,
            String etudiant,
            String numeroApogee,
            String email,
            String document,
            String service,
            LocalDateTime dateSoumission,
            String etat,
            LocalDateTime dateDecision,
            String motifRefus) {
    }

    public record ReclamationLigne(
            Long idReclamation,
            String referenceDemande,
            String etudiant,
            String numeroApogee,
            String document,
            String service,
            String motif,
            String message,
            String statut,
            LocalDateTime dateCreation,
            String reponse,
            LocalDateTime dateReponse,
            String preuveNom) {
    }
}