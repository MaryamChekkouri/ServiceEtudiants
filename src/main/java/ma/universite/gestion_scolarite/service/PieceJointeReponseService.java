package ma.universite.gestion_scolarite.service;

import ma.universite.gestion_scolarite.entity.Reclamation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.UUID;

/** Conserve la pièce jointe d'une réponse gestionnaire pour pouvoir renvoyer l'email. */
@Service
public class PieceJointeReponseService {
    private static final long MAX_SIZE = 5L * 1024 * 1024;
    private final Path root;

    public PieceJointeReponseService(@Value("${app.upload.reponses-reclamations:./uploads/reponses-reclamations}") String dir) {
        root = Path.of(dir).toAbsolutePath().normalize();
    }

    public void enregistrer(Reclamation reclamation, MultipartFile f) {
        if (f == null || f.isEmpty()) return;
        if (f.getSize() > MAX_SIZE) throw new IllegalArgumentException("Pièce jointe trop grande (5 Mo maximum).");
        String extension = extensionVraie(f);
        String nom = nettoie(f.getOriginalFilename());
        // Toujours utiliser une extension conforme au contenu réellement détecté.
        if (!nom.toLowerCase(java.util.Locale.ROOT).endsWith(extension)) {
            nom += extension;
        }
        String nomStocke = UUID.randomUUID() + extension;
        Path cible = root.resolve(nomStocke).normalize();
        if (!cible.startsWith(root)) throw new IllegalArgumentException("Chemin de fichier invalide.");
        try {
            Files.createDirectories(root);
            try (InputStream input = f.getInputStream(); var output = Files.newOutputStream(cible, StandardOpenOption.CREATE_NEW)) {
                input.transferTo(output);
            }
        } catch (IOException e) {
            try { Files.deleteIfExists(cible); } catch (IOException ignored) { }
            throw new IllegalStateException("Impossible d'enregistrer la pièce jointe.", e);
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int statut) {
                    if (statut != STATUS_COMMITTED) {
                        try { Files.deleteIfExists(cible); } catch (IOException ignored) { }
                    }
                }
            });
        }
        reclamation.setPieceReponse(nom, nomStocke, typeMime(extension));
    }

    public Path cheminPourEmail(Reclamation r) {
        if (r == null || r.getPieceReponseFichier() == null) return null;
        String nom = r.getPieceReponseFichier();
        if (!nom.matches("[0-9a-f-]{36}\\.(pdf|jpg|png)"))
            throw new IllegalStateException("Nom de la pièce jointe non valide.");
        Path chemin = root.resolve(nom).normalize();
        if (!chemin.startsWith(root) || !Files.isRegularFile(chemin))
            throw new IllegalStateException("Pièce jointe introuvable sur le serveur.");
        return chemin;
    }

    private String extensionVraie(MultipartFile f) {
        try (InputStream is = f.getInputStream()) {
            byte[] b = is.readNBytes(8);
            if (b.length >= 5 && b[0]=='%' && b[1]=='P' && b[2]=='D' && b[3]=='F' && b[4]=='-') return ".pdf";
            if (b.length >= 3 && (b[0]&255)==255 && (b[1]&255)==216 && (b[2]&255)==255) return ".jpg";
            if (b.length >= 8 && Arrays.equals(b,new byte[]{(byte)137,'P','N','G',13,10,26,10})) return ".png";
        } catch (IOException e) { throw new IllegalArgumentException("Fichier illisible.", e); }
        throw new IllegalArgumentException("Type de fichier refusé : PDF, JPG ou PNG uniquement.");
    }
    private String typeMime(String e) { return e.equals(".pdf") ? "application/pdf" : e.equals(".jpg") ? "image/jpeg" : "image/png"; }
    private String nettoie(String original) {
        String nom = original == null ? "document" : original.replace('\\','/');
        nom = nom.substring(nom.lastIndexOf('/')+1).replaceAll("[\\x00-\\x1f\\x7f]", "_").trim();
        return nom.isEmpty() ? "document" : nom.substring(0, Math.min(nom.length(),255));
    }
}
