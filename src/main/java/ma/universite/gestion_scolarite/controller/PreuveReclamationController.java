package ma.universite.gestion_scolarite.controller;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import ma.universite.gestion_scolarite.service.PreuveReclamationService;
import ma.universite.gestion_scolarite.service.StagePieceJointeService.Telechargement;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;

/**
 * Téléchargement de la preuve jointe à une réclamation.
 * Les droits viennent de SecurityConfig : /gestionnaire/releves/** est réservé au service des relevés, etc.
 */
@Controller
public class PreuveReclamationController {

    private static final Map<String, String> SERVICES = Map.of(
            "attestations", "Attestations",
            "releves", "Relevé de notes",
            "stages", "Convention de stage");

    private final PreuveReclamationService preuveService;

    public PreuveReclamationController(PreuveReclamationService preuveService) {
        this.preuveService = preuveService;
    }

    @GetMapping("/gestionnaire/{espace}/reclamations/{id}/preuve")
    public ResponseEntity<Resource> pourGestionnaire(@PathVariable String espace, @PathVariable Long id) {
        String nomService = SERVICES.get(espace);
        if (nomService == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return reponse(preuveService.telecharger(id, nomService));
    }

    @GetMapping("/admin/reclamations/{id}/preuve")
    public ResponseEntity<Resource> pourAdmin(@PathVariable Long id) {
        return reponse(preuveService.telecharger(id, null));
    }

    private ResponseEntity<Resource> reponse(Telechargement fichier) {
        // "inline" : le PDF ou l'image s'ouvre directement dans le navigateur.
        String disposition = ContentDisposition.inline()
                .filename(fichier.nomFichier(), StandardCharsets.UTF_8)
                .build()
                .toString();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fichier.typeMime()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .header("X-Content-Type-Options", "nosniff")
                .body(fichier.resource());
    }
}