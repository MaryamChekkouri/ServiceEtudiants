
package ma.universite.gestion_scolarite.dto;

import ma.universite.gestion_scolarite.entity.MotifReclamation;

import jakarta.validation.constraints.*;

public record CreationReclamationRequest(

        @NotNull
        MotifReclamation motif,

        @NotBlank
        @Size(min = 10, max = 2000)
        String message

) {}
