package ma.universite.gestion_scolarite.controller.gestionnaire;

import java.util.Locale;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Oriente un gestionnaire vers l'espace de son service. */
@Controller
public class GestionnaireHomeController {

    @GetMapping("/gestionnaire")
    public String home(Authentication authentication) {
        for (GrantedAuthority a : authentication.getAuthorities()) {
            String nom = a.getAuthority();
            if (nom.startsWith("SERVICE_")) {
                String espace = nom.substring("SERVICE_".length()).toLowerCase(Locale.ROOT);
                return "stages".equals(espace) || "releves".equals(espace)
                        ? "redirect:/gestionnaire/" + espace + "/dashboard"
                        : "redirect:/gestionnaire/" + espace;
            }
        }
        return "auth/aucun-service";
    }
}