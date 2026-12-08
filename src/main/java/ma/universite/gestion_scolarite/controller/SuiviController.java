
package ma.universite.gestion_scolarite.controller;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.repository.DemandeRepository;
import ma.universite.gestion_scolarite.service.SuiviService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/etudiant/suivi")
public class SuiviController {

    private final SuiviService suiviService;
    private final DemandeRepository demandeRepository;

    public SuiviController(
            SuiviService suiviService,
            DemandeRepository demandeRepository) {

        this.suiviService = suiviService;
        this.demandeRepository = demandeRepository;
    }

    public record DemanderCodeRequest(
            @NotBlank String referenceSuivi,
            @NotBlank @Email String email
    ) {}

    public record VerifierCodeRequest(
            @NotBlank String referenceSuivi,
            @NotBlank @Email String email,
            @NotBlank
            @Pattern(regexp = "\\d{6}")
            String code
    ) {}

    public record SuiviResult(
            String referenceSuivi,
            String etat,
            LocalDateTime dateSoumission,
            String motifRefus
    ) {}

    @PostMapping("/demander-code")
    public Map<String, String> demanderCode(
            @Valid @RequestBody DemanderCodeRequest request) {

        suiviService.envoyerCode(
                request.referenceSuivi(),
                request.email()
        );

        return Map.of(
                "message",
                "Si les informations correspondent, " +
                        "un code a été envoyé par email."
        );
    }

    @PostMapping("/verifier-code")
    public SuiviResult verifier(
            @Valid @RequestBody VerifierCodeRequest request,
            HttpServletRequest httpRequest) {

        Demande demande = suiviService.verifierCode(
                request.referenceSuivi(),
                request.email(),
                request.code()
        );

        // Établir une session de suivi autorisée.
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }

        HttpSession session = httpRequest.getSession(true);

        session.setAttribute(
                "suivi.demandeId", demande.getIdDemande()
        );

        session.setMaxInactiveInterval(15 * 60);

        return resultat(demande);
    }

    @GetMapping("/etat")
    public SuiviResult consulter(HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null ||
                !(session.getAttribute("suivi.demandeId")
                        instanceof Long idDemande)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vérification nécessaire"
            );
        }

        Demande demande = demandeRepository
                .findById(idDemande)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND
                ));

        return resultat(demande);
    }

    private SuiviResult resultat(Demande demande) {
        return new SuiviResult(
                demande.getReferenceSuivi(),
                demande.getEtat().name(),
                demande.getDateSoumission(),
                demande.getEtat().name().equals("REFUSEE")
                        ? demande.getMotifRefus()
                        : null
        );
    }
}
