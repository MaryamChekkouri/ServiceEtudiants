
package ma.universite.gestion_scolarite.controller;

import ma.universite.gestion_scolarite.dto.*;
import ma.universite.gestion_scolarite.service.DemandeService;

import jakarta.validation.Valid;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/etudiant/demandes")
public class DemandeController {

    private final DemandeService demandeService;

    public DemandeController(DemandeService demandeService) {
        this.demandeService = demandeService;
    }

    @PostMapping
    public ResponseEntity<DemandeResponse> creerDemande(
            @Valid @RequestBody CreationDemandeRequest request) {

        DemandeResponse response = demandeService.creer(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}
