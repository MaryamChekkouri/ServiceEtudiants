package ma.universite.gestion_scolarite.controller.gestionnaire;

import java.security.Principal;
import org.springframework.web.multipart.MultipartFile;

import ma.universite.gestion_scolarite.service.ReclamationReleveService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/gestionnaire/releves/reclamations")
public class ReclamationReleveController {

    private static final String VUE_LISTE = "releves/reclamations";
    private static final String VUE_DETAIL = "releves/reclamation-detail";
    private static final String REDIRECTION_DETAIL = "redirect:/gestionnaire/releves/reclamations/";

    private final ReclamationReleveService reclamationService;

    public ReclamationReleveController(ReclamationReleveService reclamationService) {
        this.reclamationService = reclamationService;
    }

    @GetMapping
    public String lister(Model model) {
        model.addAttribute("reclamations", reclamationService.lister());
        return VUE_LISTE;
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("reclamation", reclamationService.trouver(id));
        model.addAttribute("emailEnEchec", reclamationService.emailEnEchec(id));
        return VUE_DETAIL;
    }

    @PostMapping("/{id}/repondre")
    public String repondre(@PathVariable Long id, @RequestParam String reponse,
                           @RequestParam(name = "pieceReponse", required = false) MultipartFile pieceReponse,
                           Principal principal, RedirectAttributes attributes) {
        try {
            if (reclamationService.repondre(id, reponse, principal.getName(), pieceReponse)) {
                attributes.addFlashAttribute("succes", "Réponse envoyée à l'étudiant.");
            } else {
                attributes.addFlashAttribute(
                        "erreur", "Réponse enregistrée, mais l'envoi de l'e-mail a échoué.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributes.addFlashAttribute("erreur", e.getMessage());
        }
        return REDIRECTION_DETAIL + id;
    }

    @PostMapping("/{id}/renvoyer-email")
    public String renvoyerEmail(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            if (reclamationService.renvoyerEmail(id)) {
                attributes.addFlashAttribute("succes", "L'e-mail a été renvoyé.");
            } else {
                attributes.addFlashAttribute("erreur", "L'envoi a encore échoué.");
            }
        } catch (IllegalStateException e) {
            attributes.addFlashAttribute("erreur", e.getMessage());
        }
        return REDIRECTION_DETAIL + id;
    }
}
