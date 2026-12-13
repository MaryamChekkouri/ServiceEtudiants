
package ma.universite.gestion_scolarite.dto;

import java.time.LocalDateTime;

public record ReclamationResponse(
        Long idReclamation,
        String motif,
        String message,
        String statut,
        String reponse,
        LocalDateTime dateCreation
) {}
