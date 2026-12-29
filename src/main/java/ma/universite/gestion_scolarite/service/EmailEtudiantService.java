package ma.universite.gestion_scolarite.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;

import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

@Service
public class EmailEtudiantService {

    private final JavaMailSender mailSender;
    @Value("${spring.mail.username}")
    private String expediteur;
    public EmailEtudiantService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void envoyerMessage(String destinataire, String objet, String contenu)
            throws MessagingException {

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
        helper.setFrom("Service Etudiants <" + expediteur + ">");

        helper.setTo(destinataire);
        helper.setSubject(objet);
        helper.setText(contenu, false);

        mailSender.send(message);
    }
    public void envoyerDecision(Demande demande) throws MessagingException {

        MimeMessage message = mailSender.createMimeMessage();

        boolean avecPieceJointe =
                demande.getEtat() == EtatDemande.ACCEPTEE;

        MimeMessageHelper helper =
                new MimeMessageHelper(message, avecPieceJointe, "UTF-8");

        helper.setFrom("Service Etudiants <" + expediteur + ">");
        helper.setTo(demande.getEtudiant().getEmail());

        helper.setSubject(
                "Décision concernant votre demande - "
                        + demande.getReferenceSuivi()
        );

        String nomComplet =
                demande.getEtudiant().getPrenom() + " "
                        + demande.getEtudiant().getNom();

        // La filière vient de la base de données, l'étudiant ne la saisit pas.
        String filiere = demande.getEtudiant().getFiliere();
        String ligneFiliere = filiere == null || filiere.isBlank()
                ? ""
                : "Filière : " + filiere.trim() + "\n";

        String contenu;

        if (demande.getEtat() == EtatDemande.ACCEPTEE) {

            contenu = "Bonjour " + nomComplet + ",\n\n"
                    + "Votre demande de "
                    + demande.getTypeDocument().getLibelle()
                    + " a été acceptée.\n\n"
                    + "Vous trouverez votre document PDF en pièce jointe.\n\n"
                    + ligneFiliere
                    + "Référence : " + demande.getReferenceSuivi()
                    + "\n\nCordialement,\n"
                    + (demande.getTypeDocument().getLibelle().equals("Relevé de notes")
                    ? "Service des relevés de notes."
                    : "Service de scolarité.");
            String chemin = demande.getCheminPdf();

            if (chemin == null || chemin.isBlank()) {
                throw new IllegalStateException(
                        "Le chemin du PDF est introuvable."
                );
            }

            Path fichierPdf = Paths.get(chemin);

            if (!Files.exists(fichierPdf)) {
                throw new IllegalStateException(
                        "Le fichier PDF n'existe pas : " + chemin
                );
            }

            FileSystemResource pieceJointe =
                    new FileSystemResource(fichierPdf.toFile());

            helper.addAttachment(
                    fichierPdf.getFileName().toString(),
                    pieceJointe
            );

        } else if (demande.getEtat() == EtatDemande.REFUSEE) {

            contenu = "Bonjour " + nomComplet + ",\n\n"
                    + "Votre demande de "
                    + demande.getTypeDocument().getLibelle()
                    + " a été refusée.\n\n"
                    + "Motif du refus : "
                    + demande.getMotifRefus()
                    + "\n\n"
                    + ligneFiliere
                    + "Référence : "
                    + demande.getReferenceSuivi()
                    + "\n\nCordialement,\n"
                    + (demande.getTypeDocument().getLibelle().equals("Relevé de notes")
                    ? "Service des relevés de notes."
                    : "Service de scolarité.");

        } else {
            throw new IllegalStateException(
                    "La demande n'a pas encore été traitée."
            );
        }

        helper.setText(contenu, false);

        mailSender.send(message);
    }
}