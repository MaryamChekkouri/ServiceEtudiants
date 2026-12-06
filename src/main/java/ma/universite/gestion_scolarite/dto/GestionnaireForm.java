package ma.universite.gestion_scolarite.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class GestionnaireForm {

    @NotBlank(message = "L'identifiant est obligatoire")
    @Size(max = 100, message = "100 caracteres maximum")
    @Pattern(regexp = "^[A-Za-z0-9._-]*$",
            message = "Lettres, chiffres, point, tiret et underscore uniquement")
    private String identifiant;

    @Size(max = 72, message = "72 caracteres maximum")
    private String motDePasse;

    public String getIdentifiant() { return identifiant; }
    public void setIdentifiant(String identifiant) { this.identifiant = identifiant; }

    public String getMotDePasse() { return motDePasse; }
    public void setMotDePasse(String motDePasse) { this.motDePasse = motDePasse; }
}