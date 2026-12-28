package ma.universite.gestion_scolarite.controller.gestionnaire;

import ma.universite.gestion_scolarite.dto.FiltreDemandeForm;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.service.ReleveService;
import ma.universite.gestion_scolarite.service.StatistiquesService;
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
@RequestMapping("/gestionnaire/releves")
public class ReleveController {

    private static final String VUE_DASHBOARD = "releves/dashboard";
    private static final String VUE_HISTORIQUE = "releves/historique";
    private static final String VUE_DETAIL = "releves/detail";
    private static final String REDIRECTION_DETAIL = "redirect:/gestionnaire/releves/";

    private static final String NOM_SERVICE = "Relevé de notes";

    private final ReleveService releveService;
    private final StatistiquesService statistiquesService;

    public ReleveController(ReleveService releveService, StatistiquesService statistiquesService) {
        this.releveService = releveService;
        this.statistiquesService = statistiquesService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("stats", statistiquesService.pourService(NOM_SERVICE));
        return VUE_DASHBOARD;
    }

    /** Demandes en attente uniquement (les demandes traitées sont dans l'historique). */
    @GetMapping
    public String aTraiter(Model model) {
        FiltreDemandeForm filtre = new FiltreDemandeForm();
        filtre.setEtat(EtatDemande.EN_ATTENTE);
        model.addAttribute("demandes", releveService.listerDemandes(filtre));
        model.addAttribute("titre", "Relevés de notes");
        model.addAttribute("base", "/gestionnaire/releves");
        model.addAttribute("afficherDocument", false);
        return "gestionnaire/a-traiter";
    }

    @GetMapping("/historique")
    public String historique(@ModelAttribute("filtre") FiltreDemandeForm filtre, Model model) {
        model.addAttribute("demandes", releveService.listerHistorique(filtre));
        return VUE_HISTORIQUE;
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("demande", releveService.trouverDetail(id));
        return VUE_DETAIL;
    }

    @PostMapping("/{id}/accepter")
    public String accepter(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            releveService.accepterDemande(id);
            attributes.addFlashAttribute("succes", "Le relevé a été accepté.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributes.addFlashAttribute("erreur", e.getMessage());
        }
        return REDIRECTION_DETAIL + id;
    }

    @PostMapping("/{id}/refuser")
    public String refuser(@PathVariable Long id, @RequestParam String motif,
                          RedirectAttributes attributes) {
        try {
            releveService.refuserDemande(id, motif);
            attributes.addFlashAttribute("succes", "La demande a été refusée.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributes.addFlashAttribute("erreur", e.getMessage());
        }
        return REDIRECTION_DETAIL + id;
    }

    @PostMapping("/{id}/renvoyer-email")
    public String renvoyerEmail(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            if (releveService.renvoyerEmail(id)) {
                attributes.addFlashAttribute("succes", "L'e-mail a été renvoyé.");
            } else {
                attributes.addFlashAttribute("erreur", "L'envoi de l'e-mail a échoué.");
            }
        } catch (IllegalStateException e) {
            attributes.addFlashAttribute("erreur", e.getMessage());
        }
        return REDIRECTION_DETAIL + id;
    }

    @GetMapping("/{id}/document")
    public ResponseEntity<?> telecharger(@PathVariable Long id) {
        try {
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=releve-" + id + ".pdf")
                    .body(releveService.apercu(id));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest()
                    .contentType(MediaType.parseMediaType("text/plain;charset=UTF-8"))
                    .body(e.getMessage());
        }
    }
}