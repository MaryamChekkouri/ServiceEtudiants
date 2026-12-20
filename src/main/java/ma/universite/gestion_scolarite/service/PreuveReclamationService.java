package ma.universite.gestion_scolarite.service;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.UUID;

import ma.universite.gestion_scolarite.entity.Reclamation;
import ma.universite.gestion_scolarite.repository.ReclamationRepository;
import ma.universite.gestion_scolarite.service.StagePieceJointeService.Telechargement;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** Preuve jointe à une réclamation : stockage sur disque et téléchargement. */
@Service
public class PreuveReclamationService {

    private static final long MAX_TAILLE = 5L * 1024 * 1024;

    private final Path repertoire;
    private final ReclamationRepository reclamationRepository;

    public PreuveReclamationService(
            ReclamationRepository reclamationRepository,
            @Value("${app.upload.reclamations:./uploads/reclamations}") String dossier) {

        this.reclamationRepository = reclamationRepository;
        this.repertoire = Path.of(dossier).toAbsolutePath().normalize();
    }

    public record FichierStocke(String nomOriginal, String nomStocke, String typeMime) {
    }

    private record Format(String mime, String extension) {
    }

    /** Contrôle le fichier (taille et vrai format) sans l'enregistrer. */
    public void valider(MultipartFile fichier) {
        detecterFormat(fichier);
    }

    /**
     * Enregistre le fichier sur le disque.
     * Si la transaction échoue ensuite, le fichier est supprimé.
     */
    public FichierStocke stocker(MultipartFile fichier) {

        Format format = detecterFormat(fichier);
        String nomStocke = UUID.randomUUID() + format.extension();
        Path destination = repertoire.resolve(nomStocke).normalize();

        try {
            Files.createDirectories(repertoire);
            try (InputStream entree = fichier.getInputStream();
                 var sortie = Files.newOutputStream(destination, StandardOpenOption.CREATE_NEW)) {
                entree.transferTo(sortie);
            }
        } catch (IOException e) {
            supprimer(destination);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Impossible d'enregistrer la pièce jointe", e);
        }

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        supprimer(destination);
                    }
                }
            });
        }

        return new FichierStocke(nettoyerNom(fichier.getOriginalFilename()), nomStocke, format.mime());
    }

    /**
     * Fichier d'une réclamation.
     * nomService = null pour l'admin général (tous les services),
     * sinon la réclamation doit appartenir à ce service.
     */
    @Transactional(readOnly = true)
    public Telechargement telecharger(Long idReclamation, String nomService) {

        Reclamation r = (nomService == null
                ? reclamationRepository.findById(idReclamation)
                : reclamationRepository.findByIdAndDemande_TypeDocument_Service_Nom(idReclamation, nomService))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Réclamation introuvable"));

        String nomStocke = r.getPreuveFichier();

        if (nomStocke == null || !nomStocke.matches("[0-9a-f-]{36}\\.(pdf|jpg|png)")) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucune pièce jointe");
        }

        Path chemin = repertoire.resolve(nomStocke).normalize();

        if (!chemin.startsWith(repertoire) || !Files.isRegularFile(chemin)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier non disponible");
        }

        try {
            return new Telechargement(new UrlResource(chemin.toUri()), r.getPreuveNom(), r.getPreuveType());
        } catch (MalformedURLException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Fichier illisible", e);
        }
    }

    // --------------------------------------------------------------

    private Format detecterFormat(MultipartFile fichier) {

        if (fichier == null || fichier.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pièce jointe vide");
        }
        if (fichier.getSize() > MAX_TAILLE) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "Pièce jointe trop volumineuse (5 Mo maximum)");
        }

        try (InputStream entree = fichier.getInputStream()) {
            byte[] debut = entree.readNBytes(8);

            if (commencePar(debut, new byte[]{'%', 'P', 'D', 'F', '-'})) {
                return new Format("application/pdf", ".pdf");
            }
            if (commencePar(debut, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
                return new Format("image/jpeg", ".jpg");
            }
            if (commencePar(debut, new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10})) {
                return new Format("image/png", ".png");
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Pièce jointe illisible", e);
        }

        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Pièce jointe : PDF, JPG ou PNG uniquement");
    }

    private boolean commencePar(byte[] contenu, byte[] signature) {
        return contenu.length >= signature.length
                && Arrays.equals(Arrays.copyOf(contenu, signature.length), signature);
    }

    private String nettoyerNom(String original) {
        String nom = original == null ? "" : original.replace('\\', '/');
        nom = nom.substring(nom.lastIndexOf('/') + 1).replaceAll("[\\x00-\\x1F\\x7F]", "_").trim();
        if (nom.isEmpty()) {
            nom = "preuve";
        }
        return nom.length() > 255 ? nom.substring(0, 255) : nom;
    }

    private void supprimer(Path chemin) {
        try {
            Files.deleteIfExists(chemin);
        } catch (IOException ignored) {
            // rien à faire
        }
    }
}