package ma.universite.gestion_scolarite.controller;

import ma.universite.gestion_scolarite.dto.CreationDemandeRequest;
import ma.universite.gestion_scolarite.dto.DemandeResponse;
import ma.universite.gestion_scolarite.service.DemandeService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/etudiant/demandes")
public class DemandeController {

    private final DemandeService demandeService;

    public DemandeController(DemandeService demandeService) {
        this.demandeService = demandeService;
    }

    // Demandes classiques : JSON
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<DemandeResponse> creerDemande(
            @Valid @RequestBody CreationDemandeRequest request) {

        DemandeResponse response = demandeService.creer(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Convention de stage : formulaire avec fichier
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DemandeResponse> creerStageAvecPiece(
            @Valid @RequestPart("demande") CreationDemandeRequest demande,
            @RequestPart("pieceJointe") MultipartFile pieceJointe) {

        DemandeResponse response =
                demandeService.creerAvecPiece(demande, pieceJointe);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    /** Renvoie le message d'erreur en JSON pour l'afficher tel quel sur la page. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> erreur(ResponseStatusException e) {
        return ResponseEntity
                .status(e.getStatusCode())
                .body(Map.of("message", e.getReason() == null ? "Erreur" : e.getReason()));
    }
}