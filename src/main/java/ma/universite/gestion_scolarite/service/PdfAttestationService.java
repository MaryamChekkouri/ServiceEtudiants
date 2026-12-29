package ma.universite.gestion_scolarite.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import ma.universite.gestion_scolarite.entity.Demande;
import org.springframework.stereotype.Service;

@Service
public class PdfAttestationService {

    /*
     * Génère le PDF et retourne directement son contenu.
     * Utilisé pour le téléchargement/aperçu avant acceptation.
     * Ne sauvegarde rien et ne modifie pas la demande.
     */
    public byte[] construirePdf(Demande demande) {

        String html = construireHtml(demande);

        try (ByteArrayOutputStream output =
                     new ByteArrayOutputStream()) {

            PdfRendererBuilder builder = new PdfRendererBuilder();

            builder.withHtmlContent(DocumentOfficiel.habiller(html), null);
            builder.toStream(output);
            builder.run();

            return output.toByteArray();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Erreur lors de la génération de l'attestation : "
                            + e.getMessage(),
                    e
            );
        }
    }

    /*
     * Génère et sauvegarde le PDF officiel après acceptation.
     * Retourne le chemin du fichier sauvegardé.
     */
    public String genererPdf(Demande demande) {

        try {
            Path dossier = Path.of("uploads", "attestations");

            Files.createDirectories(dossier);

            Path fichier = dossier.resolve(
                    "attestation-" + demande.getId() + ".pdf"
            );

            byte[] contenu = construirePdf(demande);

            Files.write(fichier, contenu);

            return fichier.toAbsolutePath()
                    .normalize()
                    .toString()
                    .replace("\\", "/");

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Impossible d'enregistrer l'attestation PDF.",
                    e
            );
        }
    }

    private String construireHtml(Demande demande) {

        String libelle = demande.getTypeDocument().getLibelle();

        // La filière vient de la base de données, l'étudiant ne la saisit pas.
        String filiere = demande.getEtudiant().getFiliere();
        String mentionFiliere = filiere == null || filiere.isBlank()
                ? ""
                : ", filière " + filiere.trim();

        String titre;
        String contenu;

        if (libelle.toLowerCase().contains("réussite")
                || libelle.toLowerCase().contains("reussite")) {

            titre = "ATTESTATION DE RÉUSSITE";

            contenu = "Nous attestons que l'étudiant(e) "
                    + demande.getEtudiant().getPrenom() + " "
                    + demande.getEtudiant().getNom()
                    + ", titulaire du numéro Apogée "
                    + demande.getEtudiant().getNumeroApogee()
                    + mentionFiliere
                    + ", a obtenu la réussite correspondant au document demandé.";

        } else {

            titre = "ATTESTATION DE SCOLARITÉ";

            contenu = "Nous attestons que l'étudiant(e) "
                    + demande.getEtudiant().getPrenom() + " "
                    + demande.getEtudiant().getNom()
                    + ", titulaire du numéro Apogée "
                    + demande.getEtudiant().getNumeroApogee()
                    + ", est inscrit(e) dans notre établissement"
                    + mentionFiliere + ".";
        }

        /*
         * Avant acceptation, la date de décision est nulle.
         * On affiche donc la date du jour sur le PDF téléchargé.
         * Après acceptation, on utilise la vraie date de décision.
         */
        String date = demande.getDateDecision() == null
                ? LocalDate.now().format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy")
        )
                : demande.getDateDecision().format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy")
        );

        return """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8"/>
                    <style>
                        body {
                            font-family: Arial, sans-serif;
                            margin: 60px;
                            color: #222;
                        }

                        h1 {
                            text-align: center;
                            margin-top: 100px;
                            font-size: 22px;
                            text-decoration: underline;
                        }

                        .contenu {
                            margin-top: 70px;
                            font-size: 17px;
                            line-height: 2;
                            text-align: justify;
                        }

                        .reference {
                            margin-top: 50px;
                            font-size: 13px;
                        }

                        .signature {
                            margin-top: 100px;
                            text-align: right;
                        }
                    </style>
                </head>

                <body>

                    <h1>%s</h1>

                    <div class="contenu">%s</div>

                    <div class="reference">
                        Référence de la demande : %s
                    </div>

                    <div class="signature">
                        Fait le : %s<br/><br/>
                        Le service de scolarité
                    </div>

                </body>
                </html>
                """.formatted(
                echapper(titre),
                echapper(contenu),
                echapper(demande.getReferenceSuivi()),
                echapper(date)
        );
    }

    private String echapper(String texte) {

        if (texte == null) {
            return "";
        }

        return texte
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}