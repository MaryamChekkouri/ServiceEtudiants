package ma.universite.gestion_scolarite.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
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
import org.springframework.stereotype.Service;

@Service
public class PdfConventionStageService {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final InformationSupplementaireRepository informationRepository;

    public PdfConventionStageService(InformationSupplementaireRepository informationRepository) {
        this.informationRepository = informationRepository;
    }

    public String genererPdf(Demande demande) {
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

        if (entreprise == null || debut == null || fin == null || sujet == null) {
            throw new IllegalStateException(
                    "Les informations de l'entreprise, les dates et le sujet du stage sont obligatoires.");
        }

        LocalDate dateDebut = parserDate(debut, "date de début");
        LocalDate dateFin = parserDate(fin, "date de fin");
        if (dateFin.isBefore(dateDebut)) {
            throw new IllegalArgumentException(
                    "La date de fin du stage doit être postérieure à sa date de début.");
        }

        String html = construireHtml(demande, entreprise, dateDebut, dateFin, sujet);
        Path fichier = Path.of("uploads", "conventions",
                "convention-stage-" + demande.getId() + ".pdf");

        try {
            Files.createDirectories(fichier.getParent());
            try (ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
                PdfRendererBuilder builder = new PdfRendererBuilder();
                builder.withHtmlContent(DocumentOfficiel.habiller(html), null);
                builder.toStream(sortie);
                builder.run();
                Files.write(fichier, sortie.toByteArray());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de générer la convention de stage.", e);
        }

        return fichier.toAbsolutePath().normalize().toString().replace("\\", "/");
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
                                  LocalDate debut, LocalDate fin, String sujet) {
        return """
                <!DOCTYPE html>
                <html><head><meta charset="UTF-8"/>
                <style>
                    body { font-family: Arial, sans-serif; margin: 55px; color: #222; }
                    h1 { text-align: center; margin: 45px 0; font-size: 22px; }
                    p { font-size: 15px; line-height: 1.8; text-align: justify; }
                    .reference { margin-top: 40px; font-size: 12px; }
                    .signature { margin-top: 90px; text-align: right; }
                </style></head><body>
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
                echapper(demande.getEtudiant().getPrenom()),
                echapper(demande.getEtudiant().getNom()),
                echapper(demande.getEtudiant().getNumeroApogee()),
                echapper(entreprise),
                debut.format(FORMAT_DATE),
                fin.format(FORMAT_DATE),
                echapper(sujet),
                echapper(demande.getReferenceSuivi()),
                demande.getDateDecision() == null ? "" : demande.getDateDecision().format(FORMAT_DATE));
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
