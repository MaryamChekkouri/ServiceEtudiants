package ma.universite.gestion_scolarite.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;

/** Ajoute le logo de l'école et le bloc cachet/signature à un document HTML avant sa conversion en PDF. */
final class DocumentOfficiel {

    private static final String LOGO = "/static/images/logo-ensat.png";
    // Image de démonstration : à remplacer par celle fournie et autorisée par l'administration.
    private static final String CACHET = "/documents/cachet-signature.png";

    private DocumentOfficiel() {
    }

    static String habiller(String html) {
        String entete = "<div style=\"text-align: center; border-bottom: 2px solid #1d4a94; "
                + "padding-bottom: 8px; margin-bottom: 15px;\">"
                + "<img src=\"" + image(LOGO) + "\" style=\"width: 330px;\" alt=\"Logo ENSA Tétouan\"/></div>";
        String visa = "<div style=\"text-align: right; margin-top: 15px; page-break-inside: avoid;\">"
                + "<p style=\"text-align: right; margin: 0;\"><b>Cachet et signature</b></p>"
                + "<img src=\"" + image(CACHET) + "\" style=\"width: 160px;\" alt=\"Cachet et signature\"/></div>";
        return html.replace("<body>", "<body>" + entete)
                .replace("</body>", visa + "</body>");
    }

    private static String image(String chemin) {
        try (InputStream flux = DocumentOfficiel.class.getResourceAsStream(chemin)) {
            if (flux == null) {
                throw new IllegalStateException("Image introuvable : " + chemin);
            }
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(flux.readAllBytes());
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire l'image : " + chemin, e);
        }
    }
}
