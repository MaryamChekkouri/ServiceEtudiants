package ma.universite.gestion_scolarite.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * Réclamation de l'étudiant : mêmes informations d'identité que pour une demande,
 * puis un bloc par demande concernée (référence + message).
 * Le motif n'est pas envoyé : il dépend de l'état de chaque demande.
 */
public record CreationReclamationRequest(

        @NotBlank @Email
        String email,

        @NotBlank @Size(max = 20)
        String numeroApogee,

        @NotBlank @Size(max = 10)
        String cin,

        @NotEmpty @Size(max = 5)
        List<@Valid DemandeConcernee> demandes

) {

    public record DemandeConcernee(

            @NotBlank @Size(max = 60)
            String reference,

            @NotBlank @Size(min = 10, max = 2000)
            String message

    ) {}
}