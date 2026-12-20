
package ma.universite.gestion_scolarite.controller;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.entity.Etudiant;
import ma.universite.gestion_scolarite.repository.DemandeRepository;
import ma.universite.gestion_scolarite.repository.EtudiantRepository;
import ma.universite.gestion_scolarite.service.EmailEtudiantService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/etudiant/suivi")
public class SuiviController {

    private static final String MESSAGE =
            "Si les informations correspondent, "
                    + "un code de vérification vous a été envoyé.";

    private final DemandeRepository demandeRepository;
    private final EtudiantRepository etudiantRepository;
    private final EmailEtudiantService emailService;
    private final PasswordEncoder encoder;

    private final SecureRandom random = new SecureRandom();

    public SuiviController(
            DemandeRepository demandeRepository,
            EtudiantRepository etudiantRepository,
            EmailEtudiantService emailService,
            PasswordEncoder encoder) {

        this.demandeRepository = demandeRepository;
        this.etudiantRepository = etudiantRepository;
        this.emailService = emailService;
        this.encoder = encoder;
    }

    // ==============================================
    // DTO
    // ==============================================

    public record IdentiteRequest(
            @NotBlank @Email String email,
            @NotBlank String numeroApogee,
            @NotBlank String cin
    ) {}

    public record VerificationRequest(
            @NotBlank
            @Pattern(regexp = "\\d{6}")
            String code
    ) {}

    public record ApercuRequest(
            @NotBlank String reference,
            @NotBlank @Email String email,
            @NotBlank String numeroApogee,
            @NotBlank String cin
    ) {}

    public record ApercuDemande(
            String document,
            String etat
    ) {}

    public record DemandeSuivie(
            String referenceSuivi,
            String document,
            String etat,
            LocalDateTime dateSoumission,
            LocalDateTime dateDecision,
            String motifRefus
    ) {}

    // ==============================================
    // VERIFIER LES TROIS INFORMATIONS
    // ==============================================

    private Optional<Etudiant> chercherEtudiant(
            String email,
            String apogee,
            String cin) {

        return etudiantRepository
                .findByEmailAndNumeroApogeeAndCin(
                        email.trim().toLowerCase(Locale.ROOT),
                        apogee.trim(),
                        cin.trim().toUpperCase(Locale.ROOT)
                );
    }

    // ==============================================
    // 1. DEMANDER UN CODE PAR EMAIL
    // ==============================================

    @PostMapping("/demander-code")
    public Map<String, String> demanderCode(
            @Valid @RequestBody IdentiteRequest request,
            HttpServletRequest httpRequest) {

        HttpSession session = httpRequest.getSession(true);
        LocalDateTime maintenant = LocalDateTime.now();

        // Limiter les envois à une fois par minute
        // pour cette session.
        Object dernier = session.getAttribute("suivi.dernierEnvoi");

        if (dernier instanceof LocalDateTime date
                && date.isAfter(maintenant.minusSeconds(60))) {
            System.out.println("[SUIVI] Envoi bloque : limite de 60 secondes");
            return Map.of("message", MESSAGE);
        }

        session.setAttribute(
                "suivi.dernierEnvoi",
                maintenant
        );

        // Une nouvelle vérification annule la précédente.
        session.removeAttribute("suivi.etudiantId");
        session.removeAttribute("suivi.codeHash");
        session.removeAttribute("suivi.codeEtudiantId");
        session.removeAttribute("suivi.expiration");
        session.removeAttribute("suivi.tentatives");

        Optional<Etudiant> resultat = chercherEtudiant(
                request.email(),
                request.numeroApogee(),
                request.cin()
        );

        if (resultat.isEmpty()) {
            System.out.println("[SUIVI] Etudiant introuvable dans MySQL");
            return Map.of("message", MESSAGE);
        }
        System.out.println("[SUIVI] Etudiant trouve dans MySQL");
        Etudiant etudiant = resultat.get();

        String code = String.format(
                Locale.ROOT,
                "%06d",
                random.nextInt(1_000_000)
        );

        session.setAttribute(
                "suivi.codeHash",
                encoder.encode(code)
        );

        session.setAttribute(
                "suivi.codeEtudiantId",
                etudiant.getId()
        );

        session.setAttribute(
                "suivi.expiration",
                maintenant.plusMinutes(10)
        );

        session.setAttribute("suivi.tentatives", 0);

        try {
            System.out.println("[SUIVI] Debut envoi SMTP");

            emailService.envoyerMessage(
                    etudiant.getEmail(),
                    "Code de vérification - ENSA Tétouan",
                    "Votre code de suivi est : " + code
                            + "\nCe code expire dans 10 minutes."
            );

            System.out.println("[SUIVI] Message accepte par le serveur SMTP");


        } catch (Exception exception) {

            System.err.println(
                    "[SUIVI] ERREUR ENVOI EMAIL : "
                            + exception.getClass().getSimpleName()
            );

            exception.printStackTrace();

            session.removeAttribute("suivi.codeHash");
            session.removeAttribute("suivi.codeEtudiantId");
            session.removeAttribute("suivi.expiration");

            // Permettre de réessayer après un échec SMTP.
            session.removeAttribute("suivi.dernierEnvoi");

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Envoi de l'email impossible",
                    exception
            );
        }


        return Map.of("message", MESSAGE);
    }

    // ==============================================
    // 2. VERIFIER LE CODE
    // ==============================================

    @PostMapping("/verifier-code")
    public Map<String, String> verifierCode(
            @Valid @RequestBody VerificationRequest request,
            HttpServletRequest httpRequest) {

        HttpSession session = httpRequest.getSession(false);

        if (session == null) {
            throw codeInvalide();
        }

        Object empreinte =
                session.getAttribute("suivi.codeHash");

        Object expiration =
                session.getAttribute("suivi.expiration");

        Object etudiantId =
                session.getAttribute("suivi.codeEtudiantId");

        Object essais =
                session.getAttribute("suivi.tentatives");

        if (!(empreinte instanceof String hash)
                || !(expiration instanceof LocalDateTime fin)
                || !(etudiantId instanceof Long id)
                || !fin.isAfter(LocalDateTime.now())) {

            throw codeInvalide();
        }

        int tentatives = essais instanceof Integer nombre
                ? nombre
                : 0;

        if (tentatives >= 5) {
            throw codeInvalide();
        }

        session.setAttribute(
                "suivi.tentatives",
                tentatives + 1
        );

        if (!encoder.matches(request.code(), hash)) {

            if (tentatives + 1 >= 5) {
                session.removeAttribute("suivi.codeHash");
            }

            throw codeInvalide();
        }

        // Réduire le risque de fixation de session.
        httpRequest.changeSessionId();

        // Supprimer le code après utilisation.
        session.removeAttribute("suivi.codeHash");
        session.removeAttribute("suivi.codeEtudiantId");
        session.removeAttribute("suivi.expiration");
        session.removeAttribute("suivi.tentatives");

        // Autoriser uniquement les demandes
        // de cet étudiant.
        session.setAttribute("suivi.etudiantId", id);

        session.setMaxInactiveInterval(15 * 60);

        return Map.of(
                "message",
                "Identité vérifiée avec succès"
        );
    }

    // ==============================================
    // 3. ETUDIANT AUTORISE
    // ==============================================

    private Long etudiantVerifie(
            HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null
                || !(session.getAttribute("suivi.etudiantId")
                instanceof Long id)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vérification par email nécessaire"
            );
        }

        return id;
    }

    // ==============================================
    // 4. TOUTES LES DEMANDES
    // ==============================================

    @GetMapping("/mes-demandes")
    @Transactional(readOnly = true)
    public List<DemandeSuivie> mesDemandes(
            HttpServletRequest request) {

        Long idEtudiant = etudiantVerifie(request);

        return demandeRepository
                .findByEtudiant_IdOrderByDateSoumissionDesc(
                        idEtudiant
                )
                .stream()
                .map(d -> new DemandeSuivie(
                        d.getReferenceSuivi(),
                        d.getTypeDocument().getLibelle(),
                        d.getEtat().name(),
                        d.getDateSoumission(),
                        d.getDateDecision(),
                        d.getEtat() == EtatDemande.REFUSEE
                                ? d.getMotifRefus()
                                : null
                ))
                .toList();
    }

    // ==============================================
    // 5. APERCU POUR LE FORMULAIRE RECLAMATION
    // ==============================================

    @PostMapping("/rechercher")
    @Transactional(readOnly = true)
    public ApercuDemande rechercher(
            @Valid @RequestBody ApercuRequest request) {

        Etudiant etudiant = chercherEtudiant(
                request.email(),
                request.numeroApogee(),
                request.cin()
        ).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Demande introuvable"
        ));

        String reference = request.reference()
                .trim()
                .toUpperCase(Locale.ROOT);

        Demande demande = demandeRepository
                .findByReferenceSuivi(reference)
                .filter(d -> d.getEtudiant() != null
                        && d.getEtudiant().getId()
                        .equals(etudiant.getId()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable"
                ));

        // Ne pas renvoyer le nom ni le motif
        // de refus depuis cet endpoint public.
        return new ApercuDemande(
                demande.getTypeDocument().getLibelle(),
                demande.getEtat().name()
        );
    }

    private ResponseStatusException codeInvalide() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Code incorrect, expiré ou trop de tentatives"
        );
    }
}
