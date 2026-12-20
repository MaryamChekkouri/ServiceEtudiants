package ma.universite.gestion_scolarite.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;

import ma.universite.gestion_scolarite.dto.CreationReclamationRequest;
import ma.universite.gestion_scolarite.dto.ReclamationResponse;
import ma.universite.gestion_scolarite.service.ReclamationService;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.server.ResponseStatusException;

/**
 * Réclamation de l'étudiant : formulaire autonome, sans session.
 * Envoi en multipart : la partie "reclamation" (JSON) et, si besoin,
 * les fichiers "preuve0", "preuve1"... (un par bloc).
 */
@RestController
@RequestMapping("/api/etudiant/reclamations")
public class ReclamationController {

    private final ReclamationService reclamationService;

    public ReclamationController(ReclamationService reclamationService) {
        this.reclamationService = reclamationService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<ReclamationResponse>> creer(
            @Valid @RequestPart("reclamation") CreationReclamationRequest request,
            MultipartHttpServletRequest multipart) {

        Map<Integer, MultipartFile> preuves = new HashMap<>();
        for (int i = 0; i < request.demandes().size(); i++) {
            MultipartFile fichier = multipart.getFile("preuve" + i);
            if (fichier != null && !fichier.isEmpty()) {
                preuves.put(i, fichier);
            }
        }

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(reclamationService.creer(request, preuves));
    }

    /** Renvoie le message d'erreur en JSON pour l'afficher tel quel sur la page. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> erreur(ResponseStatusException e) {
        return ResponseEntity
                .status(e.getStatusCode())
                .body(Map.of("message", e.getReason() == null ? "Erreur" : e.getReason()));
    }
}