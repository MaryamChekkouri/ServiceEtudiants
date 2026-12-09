
package ma.universite.gestion_scolarite.controller;

import ma.universite.gestion_scolarite.dto.*;
import ma.universite.gestion_scolarite.service.ReclamationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/etudiant/reclamations")
public class ReclamationController {

    private final ReclamationService reclamationService;

    public ReclamationController(
            ReclamationService reclamationService) {

        this.reclamationService = reclamationService;
    }

    private Long demandeVerifiee(HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session == null ||
                !(session.getAttribute("suivi.demandeId")
                        instanceof Long idDemande)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Vérification par email nécessaire"
            );
        }

        return idDemande;
    }

    @PostMapping
    public ResponseEntity<ReclamationResponse> creer(
            @Valid @RequestBody CreationReclamationRequest request,
            HttpServletRequest httpRequest) {

        Long idDemande = demandeVerifiee(httpRequest);

        ReclamationResponse resultat =
                reclamationService.creer(idDemande, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(resultat);
    }

    @GetMapping
    public List<ReclamationResponse> consulter(
            HttpServletRequest request) {

        Long idDemande = demandeVerifiee(request);

        return reclamationService.consulter(idDemande);
    }
}
