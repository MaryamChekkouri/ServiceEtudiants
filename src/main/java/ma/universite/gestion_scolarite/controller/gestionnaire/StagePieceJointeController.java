
package ma.universite.gestion_scolarite.controller.gestionnaire;

import ma.universite.gestion_scolarite.service.StagePieceJointeService;

import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/gestionnaire/stages")
public class StagePieceJointeController {

    private final StagePieceJointeService service;

    public StagePieceJointeController(
            StagePieceJointeService service) {
        this.service = service;
    }

    @GetMapping(
            "/{idDemande}/pieces-jointes/{idPiece}/telecharger"
    )
    public ResponseEntity<Resource> telecharger(
            @PathVariable Long idDemande,
            @PathVariable Long idPiece) {

        var fichier = service.telechargerPourStage(
                idDemande, idPiece
        );

        String disposition = ContentDisposition.attachment()
                .filename(
                        fichier.nomFichier(),
                        StandardCharsets.UTF_8
                )
                .build()
                .toString();

        return ResponseEntity.ok()
                .contentType(
                        MediaType.parseMediaType(
                                fichier.typeMime()
                        )
                )
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        disposition
                )
                .header(
                        "X-Content-Type-Options",
                        "nosniff"
                )
                .body(fichier.resource());
    }
}
