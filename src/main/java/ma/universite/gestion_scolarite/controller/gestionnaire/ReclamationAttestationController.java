package ma.universite.gestion_scolarite.controller.gestionnaire;

import java.security.Principal;
import org.springframework.web.multipart.MultipartFile;
import ma.universite.gestion_scolarite.service.ReclamationAttestationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/gestionnaire/attestations/reclamations")
public class ReclamationAttestationController {

    private static final String REDIRECTION = "redirect:/gestionnaire/attestations/reclamations/";

    private final ReclamationAttestationService reclamationService;

    public ReclamationAttestationController(ReclamationAttestationService reclamationService) {
        this.reclamationService = reclamationService;
    }

    @GetMapping
    public String lister(Model model) {
        model.addAttribute("reclamations", reclamationService.lister());
        return "attestations/reclamations";
    }

    @GetMapping("/{id}")
    public String afficherDetail(@PathVariable Long id, Model model) {
        model.addAttribute("reclamation", reclamationService.trouver(id));
        model.addAttribute("emailEnEchec", reclamationService.emailEnEchec(id));
        return "attestations/reclamation-detail";
    }

    @PostMapping("/{id}/repondre")
    public String repondre(@PathVariable Long id, @RequestParam String reponse,
                           @RequestParam(name = "pieceReponse", required = false) MultipartFile pieceReponse,
                           Principal principal, RedirectAttributes attributes) {
        try {
            if (reclamationService.repondre(id, reponse, principal.getName(), pieceReponse)) {
                attributes.addFlashAttribute("succes", "Réponse envoyée à l'étudiant.");
            } else {
                attributes.addFlashAttribute("erreur",
                        "Réponse enregistrée, mais l'envoi de l'e-mail a échoué.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributes.addFlashAttribute("erreur", e.getMessage());
        }
        return REDIRECTION + id;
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
        return REDIRECTION + id;
    }
}