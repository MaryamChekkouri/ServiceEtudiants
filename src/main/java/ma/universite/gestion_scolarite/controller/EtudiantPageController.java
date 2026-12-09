
package ma.universite.gestion_scolarite.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class EtudiantPageController {

    @GetMapping("/")
    public String accueil() {
        return "etudiant/accueil";
    }
    @GetMapping("/confirmation")
    public String confirmation() {
        return "etudiant/confirmation";
    }
    @GetMapping("/suivi")
    public String suivi() {
        return "etudiant/suivi";
    }
    @GetMapping("/reclamation")
    public String reclamation() {
        return "etudiant/reclamation";
    }
}
