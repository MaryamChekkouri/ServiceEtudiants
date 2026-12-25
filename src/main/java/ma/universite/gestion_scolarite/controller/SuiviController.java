package ma.universite.gestion_scolarite.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.entity.Etudiant;
import ma.universite.gestion_scolarite.repository.DemandeRepository;
import ma.universite.gestion_scolarite.repository.EtudiantRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.Locale;

@RestController
@RequestMapping("/api/etudiant/suivi")
public class SuiviController {
    private final DemandeRepository demandeRepository;
    private final EtudiantRepository etudiantRepository;

    public SuiviController(DemandeRepository demandeRepository, EtudiantRepository etudiantRepository) {
        this.demandeRepository = demandeRepository;
        this.etudiantRepository = etudiantRepository;
    }

    public record RechercheRequest(
            @NotBlank String reference, String email, String numeroApogee, String cin) { }

    public record DemandeSuivie(
            String referenceSuivi, String document, String etat,
            LocalDateTime dateSoumission, LocalDateTime dateDecision, String motifRefus) { }

    @PostMapping("/rechercher")
    @Transactional(readOnly = true)
    public DemandeSuivie rechercher(@Valid @RequestBody RechercheRequest r) {
        String reference = r.reference().trim().toUpperCase(Locale.ROOT);
        // Le formulaire de réclamation conserve le contrôle du propriétaire.
        if (r.email() != null || r.numeroApogee() != null || r.cin() != null) {
            if (!rempli(r.email()) || !rempli(r.numeroApogee()) || !rempli(r.cin())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Identité incomplète");
            }
            Etudiant etudiant = etudiantRepository.findByEmailAndNumeroApogeeAndCin(
                            r.email().trim().toLowerCase(Locale.ROOT),
                            r.numeroApogee().trim(), r.cin().trim().toUpperCase(Locale.ROOT))
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Référence ou identité incorrecte"));
            return demandeRepository.findByReferenceSuivi(reference)
                    .filter(d -> d.getEtudiant() != null && etudiant.getId().equals(d.getEtudiant().getId()))
                    .map(this::convertir)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        }

        // Les anciennes références séquentielles sont trop faciles à deviner.
        if (!reference.matches("REF-[A-F0-9]{8}-[A-F0-9]{4}-4[A-F0-9]{3}-[89AB][A-F0-9]{3}-[A-F0-9]{12}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Référence longue requise");
        }
        Demande demande = demandeRepository.findByReferenceSuivi(reference)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (demande.getEtat() != EtatDemande.EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Demande déjà traitée");
        }
        return convertir(demande);
    }

    private DemandeSuivie convertir(Demande d) {
        return new DemandeSuivie(d.getReferenceSuivi(), d.getTypeDocument().getLibelle(),
                d.getEtat().name(), d.getDateSoumission(), d.getDateDecision(), null);
    }
    private boolean rempli(String value) { return value != null && !value.isBlank(); }
}
