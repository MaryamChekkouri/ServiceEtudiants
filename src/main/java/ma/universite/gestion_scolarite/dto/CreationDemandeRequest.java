
package ma.universite.gestion_scolarite.dto;

import jakarta.validation.constraints.*;
import java.util.Map;

public record CreationDemandeRequest(

        @NotBlank
        @Email
        String email,

        @NotBlank
        String numeroApogee,

        @NotBlank
        String cin,

        @NotNull
        @Positive
        Long idTypeDocument,

        @NotNull
        Map<String, String> informations
) {}
