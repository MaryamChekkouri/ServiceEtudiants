package ma.universite.gestion_scolarite.controller.admin;

import ma.universite.gestion_scolarite.service.AffectationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/services")
public class ServiceAdminController {

    private final AffectationService affectationService;

    public ServiceAdminController(AffectationService affectationService) {
        this.affectationService = affectationService;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("services", affectationService.listerServices());
        model.addAttribute("gestionnaires", affectationService.listerGestionnairesActifs());
        return "admin/services";
    }

    @PostMapping("/{id}/affectation")
    public String affecter(@PathVariable Long id,
                           @RequestParam(required = false) Long idAdmin,
                           RedirectAttributes redirect) {
        try {
            affectationService.affecter(id, idAdmin);
            redirect.addFlashAttribute("message",
                    idAdmin == null ? "Affectation retiree." : "Gestionnaire affecte avec succes.");
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("erreur", e.getMessage());
        }
        return "redirect:/admin/services";
    }
}