package ma.universite.gestion_scolarite.controller.gestionnaire;

import ma.universite.gestion_scolarite.dto.FiltreDemandeForm;
import ma.universite.gestion_scolarite.service.AttestationService;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/gestionnaire/attestations")
public class AttestationController {

    private static final String VUE_LISTE = "attestations/liste";
    private static final String VUE_DETAIL = "attestations/detail";
    private static final String VUE_HISTORIQUE = "attestations/historique";
    private static final String REDIRECTION_DETAIL =
            "redirect:/gestionnaire/attestations/";

    private final AttestationService attestationService;

    public AttestationController(AttestationService attestationService) {
        this.attestationService = attestationService;
    }

    @GetMapping
    public String lister(
            @ModelAttribute("filtre") FiltreDemandeForm filtre,
            Model model) {

        model.addAttribute(
                "demandes",
                attestationService.listerDemandes(filtre)
        );
        model.addAttribute("titre", "Demandes d'attestation");

        return VUE_LISTE;
    }

    @GetMapping("/historique")
    public String afficherHistorique(
            @ModelAttribute("filtre") FiltreDemandeForm filtre,
            Model model) {

        model.addAttribute(
                "demandes",
                attestationService.listerHistorique(filtre)
        );

        return VUE_HISTORIQUE;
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

    /*
     * Télécharger l'attestation demandée par l'étudiant.
     * Cette action ne modifie pas l'état de la demande.
     */
    @GetMapping("/{id}/document")
    public ResponseEntity<byte[]> telechargerAttestation(
            @PathVariable Long id) {

        byte[] pdf = attestationService.genererApercu(id);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=attestation-" + id + ".pdf"
                )
                .body(pdf);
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

        return REDIRECTION_DETAIL + id;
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

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "erreur",
                    e.getMessage()
            );
        }

        return REDIRECTION_DETAIL + id;
    }

    @PostMapping("/{id}/renvoyer-email")
    public String renvoyerEmail(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {
            if (attestationService.renvoyerEmail(id)) {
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
            redirectAttributes.addFlashAttribute(
                    "erreur",
                    e.getMessage()
            );
        }

        return REDIRECTION_DETAIL + id;
    }
}