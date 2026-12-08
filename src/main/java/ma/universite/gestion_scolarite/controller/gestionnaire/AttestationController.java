
package ma.universite.gestion_scolarite.controller.gestionnaire;

import ma.universite.gestion_scolarite.service.AttestationService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ma.universite.gestion_scolarite.dto.FiltreDemandeForm;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
@RequestMapping("/gestionnaire/attestations")
public class AttestationController {

    private static final String VUE_LISTE = "attestations/liste";
    private static final String VUE_DETAIL = "attestations/detail";

    private final AttestationService attestationService;

    public AttestationController(AttestationService attestationService) {
        this.attestationService = attestationService;
    }

    @GetMapping
    public String lister(@ModelAttribute("filtre") FiltreDemandeForm filtre, Model model) {
        model.addAttribute("demandes", attestationService.listerDemandes(filtre));
        model.addAttribute("titre", "Demandes d'attestation");
        return VUE_LISTE;
    }

    @GetMapping("/historique")
    public String afficherHistorique(
            @ModelAttribute("filtre") FiltreDemandeForm filtre, Model model) {
        model.addAttribute("demandes", attestationService.listerHistorique(filtre));
        return "attestations/historique";
    }

    @GetMapping("/{id}")
    public String afficherDetail(
            @PathVariable Long id,
            Model model) {

        model.addAttribute(
                "demande",
                attestationService.trouverDetail(id)
        );

        model.addAttribute("titre", "Détail de la demande");

        return VUE_DETAIL;
    }
    @PostMapping("/{id}/refuser")
    public String refuser(
            @PathVariable Long id,
            @RequestParam String motif,
            RedirectAttributes redirectAttributes) {

        try {
            attestationService.refuserDemande(id, motif);

            redirectAttributes.addFlashAttribute(
                    "succes",
                    "La demande a été refusée avec succès."
            );

        } catch (IllegalArgumentException | IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                    "erreur",
                    e.getMessage()
            );
        }

        return "redirect:/gestionnaire/attestations/" + id;
    }
    @PostMapping("/{id}/accepter")
    public String accepter(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            attestationService.accepterDemande(id);

            redirectAttributes.addFlashAttribute(
                    "succes",
                    "La demande a été acceptée avec succès."
            );

        } catch (IllegalStateException e) {

            redirectAttributes.addFlashAttribute(
                    "erreur",
                    e.getMessage()
            );
        }

        return "redirect:/gestionnaire/attestations/" + id;
    }

    @PostMapping("/{id}/renvoyer-email")
    public String renvoyerEmail(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            boolean envoye = attestationService.renvoyerEmail(id);

            if (envoye) {
                redirectAttributes.addFlashAttribute(
                        "succes",
                        "L'email a été renvoyé avec succès."
                );
            } else {
                redirectAttributes.addFlashAttribute(
                        "erreur",
                        "L'envoi a échoué. Vérifiez la configuration email."
                );
            }

        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("erreur", e.getMessage());
        }

        return "redirect:/gestionnaire/attestations/" + id;
    }
}
