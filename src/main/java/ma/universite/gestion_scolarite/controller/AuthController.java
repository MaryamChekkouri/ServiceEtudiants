package ma.universite.gestion_scolarite.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AuthController {

    private static final String REDIRECTION_CONNEXION = "redirect:/login";

    @GetMapping("/")
    public String accueil() {
        return REDIRECTION_CONNEXION;
    }

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }
}