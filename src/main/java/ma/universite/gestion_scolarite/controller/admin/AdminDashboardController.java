package ma.universite.gestion_scolarite.controller.admin;

import ma.universite.gestion_scolarite.service.StatistiquesService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminDashboardController {

    private final StatistiquesService statistiquesService;

    public AdminDashboardController(StatistiquesService statistiquesService) {
        this.statistiquesService = statistiquesService;
    }

    @GetMapping("/admin")
    public String dashboard(Model model) {
        model.addAttribute("stats", statistiquesService.globales());
        return "admin/dashboard";
    }
}
