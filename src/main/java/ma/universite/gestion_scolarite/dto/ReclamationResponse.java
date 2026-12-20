package ma.universite.gestion_scolarite.dto;

import java.time.LocalDateTime;

/** Une réclamation créée, renvoyée à l'étudiant après l'envoi du formulaire. */
public record ReclamationResponse(
        Long idReclamation,
        String referenceDemande,
        String document,
        String motif,
        String statut,
        LocalDateTime dateCreation
) {}