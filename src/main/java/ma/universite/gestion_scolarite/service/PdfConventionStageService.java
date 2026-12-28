package ma.universite.gestion_scolarite.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.InformationSupplementaire;
import ma.universite.gestion_scolarite.repository.InformationSupplementaireRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PdfConventionStageService {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final InformationSupplementaireRepository informationRepository;

    public PdfConventionStageService(InformationSupplementaireRepository informationRepository) {
        this.informationRepository = informationRepository;
    }

    public String genererPdf(Demande demande) {
        byte[] pdf = construirePdf(demande, false);
        Path fichier = cheminFichier(demande.getId());

        try {
            Files.createDirectories(fichier.getParent());
            Files.write(fichier, pdf);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de générer la convention de stage.", e);
        }

        return fichier.toAbsolutePath().normalize().toString().replace("\\", "/");
    }

    public byte[] construireApercu(Demande demande) {
        return construirePdf(demande, true);
    }

    private byte[] construirePdf(Demande demande, boolean apercu) {
        Map<String, String> informations = informationRepository
                .findByDemande_Id(demande.getId())
                .stream()
                .collect(Collectors.toMap(
                        information -> normaliser(information.getNomChamp()),
                        InformationSupplementaire::getValeur,
                        (premiere, ignoree) -> premiere));

        String entreprise = trouver(informations, nom ->
                nom.equals("entreprise") || nom.contains("entreprisedaccueil"));
        String debut = trouver(informations, nom ->
                nom.equals("datedebut") || (nom.contains("debut") && nom.contains("stage")));
        String fin = trouver(informations, nom ->
                nom.equals("datefin") || (nom.contains("fin") && nom.contains("stage")));
        String sujet = trouver(informations, nom ->
                nom.equals("sujet") || nom.contains("sujetdustage"));

        if (!apercu && (entreprise == null || debut == null || fin == null || sujet == null)) {
            throw new IllegalStateException(
                    "Les informations de l'entreprise, les dates et le sujet du stage sont obligatoires.");
        }

        String entrepriseDocument = apercu
                ? valeurApercu(entreprise)
                : entreprise;
        String debutDocument = formaterDate(debut, "date de début", apercu);
        String finDocument = formaterDate(fin, "date de fin", apercu);
        String sujetDocument = apercu
                ? valeurApercu(sujet)
                : sujet;

        if (!apercu) {
            LocalDate dateDebut = parserDate(debut, "date de début");
            LocalDate dateFin = parserDate(fin, "date de fin");
            if (dateFin.isBefore(dateDebut)) {
                throw new IllegalArgumentException(
                        "La date de fin du stage doit être postérieure à sa date de début.");
            }
        }

        String html = construireHtml(
                demande, entrepriseDocument, debutDocument, finDocument, sujetDocument, apercu);
        try (ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withHtmlContent(DocumentOfficiel.habiller(html), null);
            builder.toStream(sortie);
            builder.run();
            return sortie.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de générer la convention de stage.", e);
        }
    }

    public byte[] telechargerPdf(Demande demande) {
        Path fichier = cheminFichier(demande.getId());
        String cheminEnregistre = demande.getCheminPdf();
        if (cheminEnregistre == null
                || !Path.of(cheminEnregistre).toAbsolutePath().normalize().equals(fichier)
                || !Files.isRegularFile(fichier, LinkOption.NOFOLLOW_LINKS)
                || !Files.isReadable(fichier)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Convention de stage non disponible.");
        }

        try {
            return Files.readAllBytes(fichier);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire la convention de stage.", e);
        }
    }

    private Path cheminFichier(Long idDemande) {
        return Path.of("uploads", "conventions",
                "convention-stage-" + idDemande + ".pdf")
                .toAbsolutePath()
                .normalize();
    }

    private String trouver(Map<String, String> informations, Predicate<String> correspondance) {
        return informations.entrySet().stream()
                .filter(entree -> correspondance.test(entree.getKey()))
                .map(Map.Entry::getValue)
                .filter(valeur -> valeur != null && !valeur.isBlank())
                .findFirst()
                .orElse(null);
    }

    private String normaliser(String valeur) {
        return Normalizer.normalize(valeur, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
    }

    private LocalDate parserDate(String valeur, String libelle) {
        try {
            return LocalDate.parse(valeur.trim());
        } catch (java.time.format.DateTimeParseException e) {
            try {
                return LocalDate.parse(valeur.trim(),
                        DateTimeFormatter.ofPattern("d/M/uuuu"));
            } catch (java.time.format.DateTimeParseException second) {
                throw new IllegalArgumentException(
                        "La " + libelle + " du stage est invalide.", second);
            }
        }
    }

    private String construireHtml(Demande demande, String entreprise,
                                  String debut, String fin, String sujet, boolean apercu) {
        String avertissement = apercu
                ? "<p class=\"apercu\">APERÇU — NON VALABLE AVANT ACCEPTATION</p>"
                : "";
        String dateDocument = demande.getDateDecision() == null
                ? (apercu ? LocalDate.now().format(FORMAT_DATE) : "")
                : demande.getDateDecision().format(FORMAT_DATE);
        return """
                <!DOCTYPE html>
                <html><head><meta charset="UTF-8"/>
                <style>
                    body { font-family: Arial, sans-serif; margin: 55px; color: #222; }
                    h1 { text-align: center; margin: 45px 0; font-size: 22px; }
                    p { font-size: 15px; line-height: 1.8; text-align: justify; }
                    .apercu { text-align: center; color: #9a3412; font-weight: bold; }
                    .reference { margin-top: 40px; font-size: 12px; }
                    .signature { margin-top: 90px; text-align: right; }
                </style></head><body>
                %s
                <h1>CONVENTION DE STAGE</h1>
                <p>Le service de scolarité atteste que l'étudiant(e) %s %s,
                numéro Apogée %s, est autorisé(e) à effectuer un stage au sein de
                l'entreprise <strong>%s</strong>, du %s au %s.</p>
                <p><strong>Sujet du stage :</strong> %s</p>
                <p class="reference">Référence de la demande : %s</p>
                <div class="signature">Fait le : %s<br/><br/>
                Le service de scolarité</div>
                </body></html>
                """.formatted(
                avertissement,
                echapper(demande.getEtudiant().getPrenom()),
                echapper(demande.getEtudiant().getNom()),
                echapper(demande.getEtudiant().getNumeroApogee()),
                echapper(entreprise),
                echapper(debut),
                echapper(fin),
                echapper(sujet),
                echapper(demande.getReferenceSuivi()),
                dateDocument);
    }

    private String formaterDate(String valeur, String libelle, boolean apercu) {
        if (apercu) {
            if (valeur == null || valeur.isBlank()) {
                return "À renseigner";
            }
            try {
                return parserDate(valeur, libelle).format(FORMAT_DATE);
            } catch (IllegalArgumentException e) {
                return valeur.trim();
            }
        }
        return parserDate(valeur, libelle).format(FORMAT_DATE);
    }

    private String valeurApercu(String valeur) {
        return valeur == null || valeur.isBlank() ? "À renseigner" : valeur.trim();
    }

    private String echapper(String texte) {
        return texte == null ? "" : texte
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
