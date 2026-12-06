package ma.universite.gestion_scolarite.controller.admin;

import jakarta.validation.Valid;
import ma.universite.gestion_scolarite.dto.GestionnaireForm;
import ma.universite.gestion_scolarite.entity.Administrateur;
import ma.universite.gestion_scolarite.service.GestionnaireService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/gestionnaires")
public class GestionnaireController {

    private static final String VUE_LISTE = "admin/gestionnaires/liste";
    private static final String VUE_FORMULAIRE = "admin/gestionnaires/formulaire";
    private static final String REDIRECTION_LISTE = "redirect:/admin/gestionnaires";

    private final GestionnaireService service;

    public GestionnaireController(GestionnaireService service) {
        this.service = service;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("gestionnaires", service.lister());
        return VUE_LISTE;
    }

    @GetMapping("/nouveau")
    public String nouveau(Model model) {
        model.addAttribute("form", new GestionnaireForm());
        model.addAttribute("modification", false);
        model.addAttribute("action", "/admin/gestionnaires");
        return VUE_FORMULAIRE;
    }

    @PostMapping
    public String creer(@Valid @ModelAttribute("form") GestionnaireForm form,
                        BindingResult result,
                        Model model,
                        RedirectAttributes redirect) {
        verifierMotDePasse(form, result, true);
        verifierIdentifiant(form, result, null);
        if (result.hasErrors()) {
            model.addAttribute("modification", false);
            model.addAttribute("action", "/admin/gestionnaires");
            return VUE_FORMULAIRE;
        }
        service.creer(form);
        redirect.addFlashAttribute("message", "Gestionnaire cree avec succes.");
        return REDIRECTION_LISTE;
    }

    @GetMapping("/{id}/modifier")
    public String modifier(@PathVariable Long id, Model model) {
        Administrateur admin = service.trouver(id);
        GestionnaireForm form = new GestionnaireForm();
        form.setIdentifiant(admin.getIdentifiant());
        model.addAttribute("form", form);
        model.addAttribute("modification", true);
        model.addAttribute("action", "/admin/gestionnaires/" + id);
        return VUE_FORMULAIRE;
    }

    @PostMapping("/{id}")
    public String enregistrer(@PathVariable Long id,
                              @Valid @ModelAttribute("form") GestionnaireForm form,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirect) {
        service.trouver(id); // 404 si le gestionnaire n'existe pas
        verifierMotDePasse(form, result, false);
        verifierIdentifiant(form, result, id);
        if (result.hasErrors()) {
            model.addAttribute("modification", true);
            model.addAttribute("action", "/admin/gestionnaires/" + id);
            return VUE_FORMULAIRE;
        }
        service.modifier(id, form);
        redirect.addFlashAttribute("message", "Gestionnaire modifie avec succes.");
        return REDIRECTION_LISTE;
    }

    @PostMapping("/{id}/statut")
    public String changerStatut(@PathVariable Long id, RedirectAttributes redirect) {
        boolean actif = service.changerStatut(id);
        redirect.addFlashAttribute("message", actif ? "Compte active." : "Compte desactive.");
        return REDIRECTION_LISTE;
    }

    private void verifierMotDePasse(GestionnaireForm form, BindingResult result, boolean obligatoire) {
        String mdp = form.getMotDePasse();
        boolean vide = mdp == null || mdp.isBlank();
        if (vide && obligatoire) {
            result.rejectValue("motDePasse", "obligatoire", "Le mot de passe est obligatoire");
        } else if (!vide && mdp.length() < 8) {
            result.rejectValue("motDePasse", "trop.court", "8 caracteres minimum");
        }
    }

    private void verifierIdentifiant(GestionnaireForm form, BindingResult result, Long idExclu) {
        if (form.getIdentifiant() != null && !result.hasFieldErrors("identifiant")
                && service.identifiantExiste(form.getIdentifiant().trim(), idExclu)) {
            result.rejectValue("identifiant", "existe", "Cet identifiant est deja utilise");
        }
    }
}