package ma.universite.gestion_scolarite.controller;

import java.time.LocalDateTime;
import java.util.Locale;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.repository.DemandeRepository;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Suivi par référence : la référence reçue par e-mail remplace le code de vérification.
 * Seule la demande de cette référence est renvoyée, et aucune session n'est gardée.
 */
@RestController
@RequestMapping("/api/etudiant/suivi")
public class SuiviController {

    private final DemandeRepository demandeRepository;

    public SuiviController(DemandeRepository demandeRepository) {
        this.demandeRepository = demandeRepository;
    }

    public record RechercheRequest(
            @NotBlank @Size(max = 60) String reference) {
    }

    public record DemandeSuivie(
            String reference,
            String etudiant,
            String document,
            String etat,
            LocalDateTime dateSoumission,
            LocalDateTime dateDecision,
            String motifRefus) {
    }

    @PostMapping("/rechercher")
    @Transactional(readOnly = true)
    public DemandeSuivie rechercher(@Valid @RequestBody RechercheRequest request) {

        String reference = request.reference().trim().toUpperCase(Locale.ROOT);

        Demande d = demandeRepository.findByReferenceSuivi(reference)
                .filter(demande -> demande.getEtudiant() != null)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Référence introuvable"));

        return new DemandeSuivie(
                d.getReferenceSuivi(),
                d.getEtudiant().getPrenom() + " " + d.getEtudiant().getNom(),
                d.getTypeDocument().getLibelle(),
                d.getEtat().name(),
                d.getDateSoumission(),
                d.getDateDecision(),
                d.getEtat() == EtatDemande.REFUSEE ? d.getMotifRefus() : null);
    }
}