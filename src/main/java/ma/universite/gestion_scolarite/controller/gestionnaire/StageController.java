package ma.universite.gestion_scolarite.controller.gestionnaire;

import ma.universite.gestion_scolarite.dto.FiltreDemandeForm;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.service.StageService;
import ma.universite.gestion_scolarite.service.StatistiquesService;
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
@RequestMapping("/gestionnaire/stages")
public class StageController {

    private static final String VUE_DASHBOARD = "stages/dashboard";
    private static final String VUE_HISTORIQUE = "stages/historique";
    private static final String VUE_DETAIL = "stages/detail";
    private static final String REDIRECTION_DETAIL = "redirect:/gestionnaire/stages/";

    private static final String NOM_SERVICE = "Convention de stage";

    private final StageService stageService;
    private final StatistiquesService statistiquesService;

    public StageController(StageService stageService, StatistiquesService statistiquesService) {
        this.stageService = stageService;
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
        model.addAttribute("demandes", stageService.listerDemandes(filtre));
        model.addAttribute("titre", "Conventions de stage");
        model.addAttribute("base", "/gestionnaire/stages");
        return "gestionnaire/a-traiter";
    }

    @GetMapping("/historique")
    public String historique(@ModelAttribute("filtre") FiltreDemandeForm filtre, Model model) {
        model.addAttribute("demandes", stageService.listerHistorique(filtre));
        return VUE_HISTORIQUE;
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("demande", stageService.trouverDetail(id));
        return VUE_DETAIL;
    }

    @PostMapping("/{id}/accepter")
    public String accepter(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            stageService.accepterDemande(id);
            attributes.addFlashAttribute("succes", "La convention a été acceptée.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributes.addFlashAttribute("erreur", e.getMessage());
        }
        return REDIRECTION_DETAIL + id;
    }

    @PostMapping("/{id}/refuser")
    public String refuser(@PathVariable Long id, @RequestParam String motif,
                          RedirectAttributes attributes) {
        try {
            stageService.refuserDemande(id, motif);
            attributes.addFlashAttribute("succes", "La demande a été refusée.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            attributes.addFlashAttribute("erreur", e.getMessage());
        }
        return REDIRECTION_DETAIL + id;
    }

    @PostMapping("/{id}/renvoyer-email")
    public String renvoyerEmail(@PathVariable Long id, RedirectAttributes attributes) {
        try {
            if (stageService.renvoyerEmail(id)) {
                attributes.addFlashAttribute("succes", "L'e-mail a été renvoyé.");
            } else {
                attributes.addFlashAttribute("erreur", "L'envoi de l'e-mail a échoué.");
            }
        } catch (IllegalStateException e) {
            attributes.addFlashAttribute("erreur", e.getMessage());
        }
        return REDIRECTION_DETAIL + id;
    }
}