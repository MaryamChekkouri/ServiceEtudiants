
package ma.universite.gestion_scolarite.controller.gestionnaire;

import ma.universite.gestion_scolarite.service.AttestationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final AttestationService attestationService;

    public DashboardController(AttestationService attestationService) {
        this.attestationService = attestationService;
    }

    @GetMapping("/gestionnaire/dashboard")
    public String afficherDashboard(Model model) {

        model.addAttribute("totalDemandes",
                attestationService.compterTotal());

        model.addAttribute("demandesEnAttente",
                attestationService.compterEnAttente());

        model.addAttribute("demandesAcceptees",
                attestationService.compterAcceptees());

        model.addAttribute("demandesRefusees",
                attestationService.compterRefusees());

        return "attestations/dashboard";
    }
}
