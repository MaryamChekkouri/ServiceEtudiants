package ma.universite.gestion_scolarite.controller.gestionnaire;

import java.util.Locale;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Oriente un gestionnaire vers le tableau de bord de son service. */
@Controller
public class GestionnaireHomeController {

    @GetMapping("/gestionnaire")
    public String home(Authentication authentication) {
        for (GrantedAuthority a : authentication.getAuthorities()) {
            String nom = a.getAuthority();
            if (nom.startsWith("SERVICE_")) {
                String espace = nom.substring("SERVICE_".length()).toLowerCase(Locale.ROOT);
                return "attestations".equals(espace)
                        ? "redirect:/gestionnaire/dashboard"
                        : "redirect:/gestionnaire/" + espace + "/dashboard";
            }
        }
        return "auth/aucun-service";
    }
}