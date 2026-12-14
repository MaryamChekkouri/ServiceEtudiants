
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
import java.util.List;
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

    // ==================================================
    // 1. OBJETS DE REQUETE
    // ==================================================

    public record DemanderCodeRequest(
            @NotBlank String referenceSuivi,
            @NotBlank @Email String email,
            @NotBlank String numeroApogee,
            @NotBlank String cin
    ) {}

    public record VerifierCodeRequest(
            @NotBlank String referenceSuivi,
            @NotBlank @Email String email,
            @NotBlank String numeroApogee,
            @NotBlank String cin,

            @NotBlank
            @Pattern(regexp = "\\d{6}")
            String code
    ) {}

    // ==================================================
    // 2. OBJETS DE REPONSE
    // ==================================================

    // Ancien format conservé pour compatibilité.
    public record SuiviResult(
            String referenceSuivi,
            String etat,
            LocalDateTime dateSoumission,
            String motifRefus
    ) {}

    // Nouveau format pour le suivi multiple.
    public record SuiviDemande(
            Long idDemande,
            String referenceSuivi,
            String document,
            String etat,
            LocalDateTime dateSoumission,
            String motifRefus
    ) {}

    public record SelectionDemandeRequest(
            @NotNull Long idDemande
    ) {}

    // ==================================================
    // 3. DEMANDER UN CODE DE VERIFICATION
    // ==================================================

    @PostMapping("/demander-code")
    public Map<String, String> demanderCode(
            @Valid @RequestBody DemanderCodeRequest request) {

        suiviService.envoyerCode(
                request.referenceSuivi(),
                request.email(),
                request.numeroApogee(),
                request.cin()
        );

        return Map.of(
                "message",
                "Si les informations correspondent, "
                        + "un code a été envoyé par email."
        );
    }

    // ==================================================
    // 4. VERIFIER LE CODE ET IDENTIFIER L'ETUDIANT
    // ==================================================

    @PostMapping("/verifier-code")
    public SuiviResult verifier(
            @Valid @RequestBody VerifierCodeRequest request,
            HttpServletRequest httpRequest) {

        Demande demande = suiviService.verifierCode(
                request.referenceSuivi(),
                request.email(),
                request.numeroApogee(),
                request.cin(),
                request.code()
        );

        // Renouveler l'identifiant de session
        // après la vérification du code.
        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId();
        }

        HttpSession session =
                httpRequest.getSession(true);

        // Compatibilité avec les réclamations existantes.
        session.setAttribute(
                "suivi.demandeId",
                demande.getId()
        );

        // Nouvel attribut : permet de suivre
        // toutes les demandes du même étudiant.
        session.setAttribute(
                "suivi.etudiantId",
                demande.getEtudiant().getId()
        );

        // Session valable 15 minutes d'inactivité.
        session.setMaxInactiveInterval(15 * 60);

        return resultat(demande);
    }

    // ==================================================
    // 5. VERIFIER LA SESSION DE L'ETUDIANT
    // ==================================================

    private HttpSession sessionVerifiee(
            HttpServletRequest request) {

        HttpSession session =
                request.getSession(false);

        if (session == null ||
                !(session.getAttribute("suivi.etudiantId")
                        instanceof Long)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vérification par email nécessaire"
            );
        }

        return session;
    }

    private Long etudiantVerifie(
            HttpServletRequest request) {

        return (Long) sessionVerifiee(request)
                .getAttribute("suivi.etudiantId");
    }

    // ==================================================
    // 6. CONSULTER UNE DEMANDE SELECTIONNEE
    // ==================================================

    @GetMapping("/etat")
    public SuiviResult consulter(
            HttpServletRequest request) {

        Long idEtudiant = etudiantVerifie(request);

        HttpSession session =
                sessionVerifiee(request);

        Object identifiant =
                session.getAttribute("suivi.demandeId");

        if (!(identifiant instanceof Long idDemande)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Aucune demande sélectionnée"
            );
        }

        Demande demande = demandeRepository
                .findById(idDemande)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Demande introuvable"
                        )
                );

        // Vérifier que la demande appartient
        // réellement à l'étudiant connecté.
        if (demande.getEtudiant() == null ||
                !idEtudiant.equals(
                        demande.getEtudiant().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Accès non autorisé"
            );
        }

        return resultat(demande);
    }

    // ==================================================
    // 7. CONSULTER TOUTES LES DEMANDES DE L'ETUDIANT
    // ==================================================

    @GetMapping("/mes-demandes")
    public List<SuiviDemande> mesDemandes(
            HttpServletRequest request) {

        Long idEtudiant = etudiantVerifie(request);

        List<Demande> demandes = demandeRepository
                .findByEtudiant_IdOrderByDateSoumissionDesc(
                        idEtudiant
                );

        return demandes.stream()
                .map(demande -> new SuiviDemande(

                        demande.getId(),

                        demande.getReferenceSuivi(),

                        demande.getTypeDocument().getLibelle(),

                        demande.getEtat().name(),

                        demande.getDateSoumission(),

                        demande.getEtat().name().equals("REFUSEE")
                                ? demande.getMotifRefus()
                                : null
                ))
                .toList();
    }

    // ==================================================
    // 8. SELECTIONNER UNE DEMANDE POUR RECLAMATION
    // ==================================================

    @PostMapping("/selectionner-demande")
    public Map<String, String> selectionnerDemande(
            @Valid @RequestBody SelectionDemandeRequest selection,
            HttpServletRequest request) {

        Long idEtudiant = etudiantVerifie(request);

        // Rechercher la demande sélectionnée.
        Demande demande = demandeRepository
                .findById(selection.idDemande())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Demande introuvable"
                        )
                );

        // Interdire la sélection d'une demande
        // appartenant à un autre étudiant.
        if (demande.getEtudiant() == null ||
                !idEtudiant.equals(
                        demande.getEtudiant().getId())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Demande introuvable"
            );
        }

        // Garder une demande active pour
        // le module des réclamations.
        sessionVerifiee(request).setAttribute(
                "suivi.demandeId",
                demande.getId()
        );

        return Map.of(
                "message",
                "Demande sélectionnée avec succès"
        );
    }

    // ==================================================
    // 9. CONSTRUIRE LA REPONSE D'UNE DEMANDE
    // ==================================================

    private SuiviResult resultat(
            Demande demande) {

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
