
package ma.universite.gestion_scolarite.service;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.PieceJointe;
import ma.universite.gestion_scolarite.repository.PieceJointeRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.UUID;

@Service
public class StagePieceJointeService {

    private static final long MAX_TAILLE = 5L * 1024 * 1024;
    private static final String SERVICE_STAGES = "Convention de stage";

    private final Path repertoire;
    private final PieceJointeRepository pieceJointeRepository;

    public StagePieceJointeService(
            PieceJointeRepository pieceJointeRepository,
            @Value("${app.upload.dir:./uploads/pieces-jointes}")
            String uploadDir) {

        this.pieceJointeRepository = pieceJointeRepository;
        this.repertoire = Path.of(uploadDir)
                .toAbsolutePath()
                .normalize();
    }

    public void valider(MultipartFile fichier) {
        verifierFichier(fichier);
    }

    public void enregistrer(Demande demande, MultipartFile fichier) {

        TypeFichier type = verifierFichier(fichier);

        String nomOriginal =
                nettoyerNom(fichier.getOriginalFilename());

        String nomStocke =
                UUID.randomUUID() + type.extension();

        Path destination =
                repertoire.resolve(nomStocke).normalize();

        if (!destination.startsWith(repertoire)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Chemin de fichier invalide"
            );
        }

        try {
            Files.createDirectories(repertoire);

            try (
                    InputStream entree = fichier.getInputStream();
                    var sortie = Files.newOutputStream(
                            destination,
                            StandardOpenOption.CREATE_NEW)
            ) {
                entree.transferTo(sortie);
            }

        } catch (IOException e) {
            supprimerSansErreur(destination);

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Impossible d'enregistrer la pièce jointe",
                    e
            );
        }

        // Supprimer le fichier si la transaction SQL échoue.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCompletion(int status) {
                            if (status != TransactionSynchronization.STATUS_COMMITTED) {
                                supprimerSansErreur(destination);
                            }
                        }
                    }
            );
        }

        try {
            PieceJointe piece = new PieceJointe(
                    "STAGE_JUSTIFICATIF",
                    nomOriginal,
                    nomStocke,
                    type.mime(),
                    LocalDateTime.now(),
                    demande
            );

            pieceJointeRepository.save(piece);

        } catch (RuntimeException e) {
            supprimerSansErreur(destination);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public Telechargement telechargerPourStage(
            Long idDemande,
            Long idPiece) {

        PieceJointe piece = pieceJointeRepository
                .findById(idPiece)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Pièce jointe introuvable"
                ));

        Demande demande = piece.getDemande();

        if (!demande.getId().equals(idDemande)
                || !SERVICE_STAGES.equals(
                demande.getTypeDocument()
                        .getService()
                        .getNom())) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Pièce jointe introuvable pour cette demande"
            );
        }

        String nomStocke = piece.getCheminStockage();

        // Refuser tout chemin fourni ou manipulé.
        if (nomStocke == null ||
                !nomStocke.matches(
                        "[0-9a-f-]{36}\\.(pdf|jpg|png)")) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Fichier non disponible"
            );
        }

        Path chemin =
                repertoire.resolve(nomStocke).normalize();

        if (!chemin.startsWith(repertoire)
                || !Files.isRegularFile(chemin)
                || !Files.isReadable(chemin)) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Fichier non disponible"
            );
        }

        try {
            Resource resource = new UrlResource(
                    chemin.toUri()
            );

            return new Telechargement(
                    resource,
                    piece.getNomFichier(),
                    piece.getTypeMime()
            );

        } catch (MalformedURLException e) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Impossible de lire le fichier",
                    e
            );
        }
    }

    private TypeFichier verifierFichier(MultipartFile fichier) {

        if (fichier == null || fichier.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Une pièce jointe est obligatoire"
            );
        }

        if (fichier.getSize() > MAX_TAILLE) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Fichier trop volumineux (maximum 5 Mo)"
            );
        }

        try (InputStream entree = fichier.getInputStream()) {

            byte[] debut = entree.readNBytes(8);

            if (commencePar(debut,
                    new byte[]{'%', 'P', 'D', 'F', '-'})) {

                return new TypeFichier(
                        "application/pdf", ".pdf");
            }

            if (commencePar(debut,
                    new byte[]{
                            (byte) 0xFF,
                            (byte) 0xD8,
                            (byte) 0xFF
                    })) {

                return new TypeFichier(
                        "image/jpeg", ".jpg");
            }

            if (commencePar(debut,
                    new byte[]{
                            (byte) 0x89, 'P', 'N', 'G',
                            13, 10, 26, 10
                    })) {

                return new TypeFichier(
                        "image/png", ".png");
            }

        } catch (IOException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Fichier illisible",
                    e
            );
        }

        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Format invalide : PDF, JPG ou PNG uniquement"
        );
    }

    private boolean commencePar(
            byte[] contenu,
            byte[] signature) {

        return contenu.length >= signature.length
                && Arrays.equals(
                Arrays.copyOf(contenu, signature.length),
                signature
        );
    }

    private String nettoyerNom(String original) {

        String nom = original == null
                ? ""
                : original.replace('\\', '/');

        nom = nom.substring(nom.lastIndexOf('/') + 1)
                .replaceAll("[\\x00-\\x1F\\x7F]", "_")
                .trim();

        if (nom.isEmpty()) {
            nom = "justificatif";
        }

        return nom.length() > 255
                ? nom.substring(0, 255)
                : nom;
    }

    private void supprimerSansErreur(Path chemin) {
        try {
            Files.deleteIfExists(chemin);
        } catch (IOException ignored) {
        }
    }

    private record TypeFichier(
            String mime,
            String extension
    ) {}

    public record Telechargement(
            Resource resource,
            String nomFichier,
            String typeMime
    ) {}
}
