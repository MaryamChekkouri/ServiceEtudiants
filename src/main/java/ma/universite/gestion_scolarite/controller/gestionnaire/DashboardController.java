package ma.universite.gestion_scolarite.controller.gestionnaire;

import ma.universite.gestion_scolarite.service.StatistiquesService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private static final String NOM_SERVICE = "Attestations";

    private final StatistiquesService statistiquesService;

    public DashboardController(StatistiquesService statistiquesService) {
        this.statistiquesService = statistiquesService;
    }

    @GetMapping("/gestionnaire/dashboard")
    public String afficherDashboard(Model model) {
        model.addAttribute("stats", statistiquesService.pourService(NOM_SERVICE));
        return "attestations/dashboard";
    }
}