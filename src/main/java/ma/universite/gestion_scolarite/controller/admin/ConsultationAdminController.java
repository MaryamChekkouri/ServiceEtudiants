package ma.universite.gestion_scolarite.controller.admin;

import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.entity.StatutReclamation;
import ma.universite.gestion_scolarite.repository.ServiceRepository;
import ma.universite.gestion_scolarite.service.ConsultationAdminService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Demandes et réclamations de tous les services, en consultation uniquement. */
@Controller
@RequestMapping("/admin")
public class ConsultationAdminController {

    private final ConsultationAdminService consultationService;
    private final ServiceRepository serviceRepository;

    public ConsultationAdminController(ConsultationAdminService consultationService,
                                       ServiceRepository serviceRepository) {
        this.consultationService = consultationService;
        this.serviceRepository = serviceRepository;
    }

    @GetMapping("/demandes")
    public String demandes(@RequestParam(required = false) Long service,
                           @RequestParam(required = false) EtatDemande etat,
                           Model model) {
        model.addAttribute("services", serviceRepository.findAllByOrderByNomAsc());
        model.addAttribute("serviceChoisi", service);
        model.addAttribute("etatChoisi", etat);
        model.addAttribute("demandes", consultationService.demandes(service, etat));
        return "admin/demandes";
    }

    @GetMapping("/demandes/{id}")
    public String detailDemande(@PathVariable Long id, Model model) {
        model.addAttribute("demande", consultationService.detailDemande(id));
        return "admin/demande-detail";
    }

    @GetMapping("/reclamations")
    public String reclamations(@RequestParam(required = false) Long service,
                               @RequestParam(required = false) StatutReclamation statut,
                               Model model) {
        model.addAttribute("services", serviceRepository.findAllByOrderByNomAsc());
        model.addAttribute("serviceChoisi", service);
        model.addAttribute("statutChoisi", statut);
        model.addAttribute("reclamations", consultationService.reclamations(service, statut));
        return "admin/reclamations";
    }

    @GetMapping("/reclamations/{id}")
    public String detailReclamation(@PathVariable Long id, Model model) {
        model.addAttribute("reclamation", consultationService.detailReclamation(id));
        return "admin/reclamation-detail";
    }
}