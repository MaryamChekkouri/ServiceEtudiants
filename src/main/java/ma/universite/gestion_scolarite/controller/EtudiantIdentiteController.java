
package ma.universite.gestion_scolarite.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import ma.universite.gestion_scolarite.repository.EtudiantRepository;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@RestController
@RequestMapping("/api/etudiant/identite")
public class EtudiantIdentiteController {

    private final EtudiantRepository etudiantRepository;

    public EtudiantIdentiteController(
            EtudiantRepository etudiantRepository) {

        this.etudiantRepository = etudiantRepository;
    }

    public record IdentiteRequest(
            @NotBlank @Email String email,
            @NotBlank String numeroApogee,
            @NotBlank String cin
    ) {}

    @PostMapping("/verifier")
    public ResponseEntity<Void> verifier(
            @Valid @RequestBody IdentiteRequest request) {

        boolean existe = etudiantRepository
                .findByEmailAndNumeroApogeeAndCin(
                        request.email()
                                .trim()
                                .toLowerCase(Locale.ROOT),

                        request.numeroApogee().trim(),

                        request.cin()
                                .trim()
                                .toUpperCase(Locale.ROOT)
                )
                .isPresent();

        if (!existe) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informations étudiantes incorrectes"
            );
        }

        return ResponseEntity.noContent().build();
    }
}
