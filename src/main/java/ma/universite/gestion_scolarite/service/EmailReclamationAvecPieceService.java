package ma.universite.gestion_scolarite.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import java.nio.file.Files;
import java.nio.file.Path;

/** Envoi d'une réponse de gestionnaire avec justificatif facultatif. */
@Service
public class EmailReclamationAvecPieceService {
    private final JavaMailSender mailSender;
    private final String expediteur;

    public EmailReclamationAvecPieceService(JavaMailSender mailSender,
            @Value("${spring.mail.username}") String expediteur) {
        this.mailSender = mailSender;
        this.expediteur = expediteur;
    }

    public void envoyerMessageAvecPiece(String destinataire, String objet, String contenu,
                                         Path fichier, String nomOriginal) throws MessagingException {
        if (fichier == null || !Files.isRegularFile(fichier)) {
            throw new IllegalStateException("Document de réponse introuvable.");
        }
        MimeMessage mail = mailSender.createMimeMessage();
        MimeMessageHelper aide = new MimeMessageHelper(mail, true, "UTF-8");
        aide.setFrom("Service Etudiants <" + expediteur + ">");
        aide.setTo(destinataire);
        aide.setSubject(objet);
        aide.setText(contenu, false);
        aide.addAttachment(nomOriginal == null ? "reponse.pdf" : nomOriginal,
                new FileSystemResource(fichier.toFile()));
        mailSender.send(mail);
    }
}
