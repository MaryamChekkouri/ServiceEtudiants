package ma.universite.gestion_scolarite.service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.Etudiant;
import ma.universite.gestion_scolarite.entity.InformationSupplementaire;
import ma.universite.gestion_scolarite.entity.TypeDocument;
import ma.universite.gestion_scolarite.repository.InformationSupplementaireRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PdfConventionStageServiceTests {

    private static final Long DEMANDE_ID = 987654321L;

    @Mock
    private InformationSupplementaireRepository informationRepository;

    @Test
    void genereUnApercuMemeQuandLesInformationsDuStageManquent() {
        Demande demande = new Demande();
        demande.setId(DEMANDE_ID + 1);
        demande.setReferenceSuivi("STAGE-PDF-APERÇU");

        Etudiant etudiant = new Etudiant();
        etudiant.setPrenom("Sara");
        etudiant.setNom("Benali");
        etudiant.setNumeroApogee("A12345");
        demande.setEtudiant(etudiant);

        when(informationRepository.findByDemande_Id(demande.getId())).thenReturn(List.of());

        byte[] pdf = new PdfConventionStageService(informationRepository).construireApercu(demande);

        assertTrue(new String(pdf, 0, 4).startsWith("%PDF"));
    }

    @Test
    void refuseDeGenererLaConventionOfficielleSiLesInformationsManquent() {
        Demande demande = new Demande();
        demande.setId(DEMANDE_ID + 2);
        when(informationRepository.findByDemande_Id(demande.getId())).thenReturn(List.of());

        assertThrows(IllegalStateException.class,
                () -> new PdfConventionStageService(informationRepository).genererPdf(demande));
    }

    @Test
    void genereUneConventionPdfAvecLesInformationsDuStage() throws Exception {
        Demande demande = new Demande();
        demande.setId(DEMANDE_ID);
        demande.setReferenceSuivi("STAGE-PDF-TEST");
        demande.setDateDecision(LocalDateTime.now());

        Etudiant etudiant = new Etudiant();
        etudiant.setPrenom("Sara");
        etudiant.setNom("Benali");
        etudiant.setNumeroApogee("A12345");
        demande.setEtudiant(etudiant);

        TypeDocument typeDocument = new TypeDocument();
        typeDocument.setLibelle("Convention de stage");
        demande.setTypeDocument(typeDocument);

        when(informationRepository.findByDemande_Id(DEMANDE_ID)).thenReturn(List.of(
                new InformationSupplementaire("Entreprise d'accueil", "Atelier Exemple", demande),
                new InformationSupplementaire("Date de début du stage", "2026-07-01", demande),
                new InformationSupplementaire("Date de fin du stage", "2026-08-31", demande),
                new InformationSupplementaire("Sujet du stage", "Développement web", demande)));

        Path fichier = Path.of("uploads", "conventions",
                "convention-stage-" + DEMANDE_ID + ".pdf");
        try {
            PdfConventionStageService service = new PdfConventionStageService(informationRepository);
            Files.deleteIfExists(fichier);
            byte[] apercu = service.construireApercu(demande);
            assertTrue(new String(apercu, 0, 4).startsWith("%PDF"));
            assertFalse(Files.exists(fichier));

            String chemin = service.genererPdf(demande);
            demande.setCheminPdf(chemin);
            assertTrue(Files.isRegularFile(Path.of(chemin)));
            assertTrue(Files.size(Path.of(chemin)) > 0);
            assertTrue(new String(Files.readAllBytes(Path.of(chemin)), 0, 4)
                    .startsWith("%PDF"));
            assertTrue(new String(service.telechargerPdf(demande), 0, 4).startsWith("%PDF"));
        } finally {
            Files.deleteIfExists(fichier);
        }
    }
}
