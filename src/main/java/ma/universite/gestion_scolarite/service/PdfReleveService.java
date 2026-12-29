package ma.universite.gestion_scolarite.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.Note;
import ma.universite.gestion_scolarite.repository.InformationSupplementaireRepository;
import ma.universite.gestion_scolarite.repository.NoteRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

@Service
public class PdfReleveService {

    private final InformationSupplementaireRepository informationRepository;
    private final NoteRepository noteRepository;

    public PdfReleveService(InformationSupplementaireRepository informationRepository,
                            NoteRepository noteRepository) {
        this.informationRepository = informationRepository;
        this.noteRepository = noteRepository;
    }

    /** Enregistre le relevé sur le disque et retourne son chemin. */
    public String genererPdf(Demande demande) {
        Path fichier = Path.of("uploads", "releves", "releve-" + demande.getId() + ".pdf");
        try {
            Files.createDirectories(fichier.getParent());
            Files.write(fichier, construirePdf(demande));
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'enregistrer le relevé.", e);
        }
        return fichier.toString().replace("\\", "/");
    }

    public byte[] construirePdf(Demande demande) {
        String semestre = informationRepository.findByDemande_Id(demande.getId()).stream()
                .filter(info -> info.getNomChamp().equalsIgnoreCase("semestre"))
                .map(info -> info.getValeur().trim())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Le semestre n'est pas précisé."));
        List<Note> notes = noteRepository.findByEtudiant_IdAndSemestreOrderByModuleAsc(
                demande.getEtudiant().getId(), semestre);
        if (notes.isEmpty()) {
            throw new IllegalStateException("Aucune note enregistrée pour le semestre " + semestre + ".");
        }
        try (ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.withHtmlContent(DocumentOfficiel.habiller(construireHtml(demande, semestre, notes)), null);
            builder.toStream(sortie);
            builder.run();
            return sortie.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de générer le relevé.", e);
        }
    }

    private String construireHtml(Demande demande, String semestre, List<Note> notes) {
        var etudiant = demande.getEtudiant();
        // La filière vient de la base de données, l'étudiant ne la saisit pas.
        String filiere = etudiant.getFiliere();
        String ligneFiliere = filiere == null || filiere.isBlank()
                ? ""
                : "Filière : " + echapper(filiere.trim()) + "<br/>";
        StringBuilder lignes = new StringBuilder();
        BigDecimal total = BigDecimal.ZERO;
        for (Note note : notes) {
            total = total.add(note.getValeur());
            lignes.append("<tr><td>").append(echapper(note.getModule()))
                    .append("</td><td>").append(note.getValeur()).append("</td></tr>");
        }
        BigDecimal moyenne = total.divide(BigDecimal.valueOf(notes.size()), 2, RoundingMode.HALF_UP);
        return """
                <html><head><style>
                body { font-family: serif; } table { width: 100%%; border-collapse: collapse; }
                td, th { border: 1px solid black; padding: 6px; }
                th { background-color: #e8eef8; }
                h1 { text-align: center; font-size: 20px; border: 2px solid black; padding: 8px; }
                </style></head><body>
                <h1>Relevé de notes - %s</h1>
                <p>Étudiant : %s %s<br/>N° Apogée : %s<br/>CIN : %s<br/>%sRéférence : %s</p>
                <table><tr><th>Module</th><th>Note / 20</th></tr>%s</table>
                <p><b>Moyenne : %s / 20</b></p>
                <p style="text-align: right;">Fait à Tétouan, le %s</p>
                </body></html>
                """.formatted(echapper(semestre), echapper(etudiant.getPrenom()), echapper(etudiant.getNom()),
                echapper(etudiant.getNumeroApogee()), echapper(etudiant.getCin()),
                ligneFiliere,
                echapper(demande.getReferenceSuivi()), lignes, moyenne,
                java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")));
    }

    private String echapper(String valeur) {

        return HtmlUtils.htmlEscape(valeur, "UTF-8");
    }
}