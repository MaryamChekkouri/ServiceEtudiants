package ma.universite.gestion_scolarite.service;

import java.util.Optional;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.repository.DemandeRepository;
import ma.universite.gestion_scolarite.repository.InformationSupplementaireRepository;
import ma.universite.gestion_scolarite.repository.PieceJointeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StageServiceTests {

    @Mock
    private DemandeRepository demandeRepository;
    @Mock
    private InformationSupplementaireRepository informationRepository;
    @Mock
    private PieceJointeRepository pieceJointeRepository;
    @Mock
    private PdfConventionStageService pdfConventionService;
    @Mock
    private EmailEtudiantService emailEtudiantService;

    private StageService stageService;
    private Demande demande;

    @BeforeEach
    void setUp() {
        stageService = new StageService(demandeRepository, informationRepository,
                pieceJointeRepository, pdfConventionService, emailEtudiantService);
        demande = new Demande();
        demande.setId(42L);
        demande.setEtat(EtatDemande.EN_ATTENTE);
    }

    @Test
    void accepterGenereLaConventionEtConserveLaDecisionSiLEmailEchoue() throws Exception {
        when(demandeRepository.findByIdAndTypeDocument_Service_Nom(42L, "Convention de stage"))
                .thenReturn(Optional.of(demande));
        when(pdfConventionService.genererPdf(demande)).thenReturn("/tmp/convention.pdf");
        org.mockito.Mockito.doThrow(new MailSendException("SMTP indisponible"))
                .when(emailEtudiantService).envoyerDecision(demande);

        stageService.accepterDemande(42L);

        assertEquals(EtatDemande.ACCEPTEE, demande.getEtat());
        assertEquals("/tmp/convention.pdf", demande.getCheminPdf());
        assertFalse(demande.isEmailEnvoye());
        assertEquals("SMTP indisponible", demande.getErreurEmail());
        verify(demandeRepository, org.mockito.Mockito.times(2)).save(demande);
    }

    @Test
    void uneDemandeDunAutreServiceNestPasAccessible() {
        when(demandeRepository.findByIdAndTypeDocument_Service_Nom(42L, "Convention de stage"))
                .thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> stageService.trouverDetail(42L));
        verify(informationRepository, never()).findByDemande_Id(any());
    }

    @Test
    void telechargerConventionGenereUnApercuQuandLaDemandeEstEnAttente() {
        byte[] pdf = "%PDF".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        when(demandeRepository.findByIdAndTypeDocument_Service_Nom(42L, "Convention de stage"))
                .thenReturn(Optional.of(demande));
        when(pdfConventionService.construireApercu(demande)).thenReturn(pdf);

        assertArrayEquals(pdf, stageService.telechargerConvention(42L));
        verify(pdfConventionService).construireApercu(demande);
        verify(pdfConventionService, never()).telechargerPdf(any());
    }

    @Test
    void telechargerConventionRetourneLePdfPourUneDemandeAcceptee() {
        byte[] pdf = "%PDF".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        demande.setEtat(EtatDemande.ACCEPTEE);
        when(demandeRepository.findByIdAndTypeDocument_Service_Nom(42L, "Convention de stage"))
                .thenReturn(Optional.of(demande));
        when(pdfConventionService.telechargerPdf(demande)).thenReturn(pdf);

        assertArrayEquals(pdf, stageService.telechargerConvention(42L));
        verify(pdfConventionService).telechargerPdf(demande);
    }

    @Test
    void telechargerConventionEstImpossiblePourUneDemandeRefusee() {
        demande.setEtat(EtatDemande.REFUSEE);
        when(demandeRepository.findByIdAndTypeDocument_Service_Nom(42L, "Convention de stage"))
                .thenReturn(Optional.of(demande));

        assertThrows(ResponseStatusException.class, () -> stageService.telechargerConvention(42L));
        verify(pdfConventionService, never()).construireApercu(any());
        verify(pdfConventionService, never()).telechargerPdf(any());
    }

    @Test
    void refusExigeUnMotifAvantTouteLecture() {
        assertThrows(IllegalArgumentException.class,
                () -> stageService.refuserDemande(42L, "  "));
        verify(demandeRepository, never())
                .findByIdAndTypeDocument_Service_Nom(any(), anyString());
    }

    @Test
    void refuserEnregistreLeMotifEtEnvoieLaDecision() throws Exception {
        when(demandeRepository.findByIdAndTypeDocument_Service_Nom(42L, "Convention de stage"))
                .thenReturn(Optional.of(demande));

        stageService.refuserDemande(42L, " Dossier incomplet ");

        assertEquals(EtatDemande.REFUSEE, demande.getEtat());
        assertEquals("Dossier incomplet", demande.getMotifRefus());
        assertTrue(demande.isEmailEnvoye());
        assertNull(demande.getErreurEmail());
        verify(emailEtudiantService).envoyerDecision(demande);
    }

    @Test
    void listerLimiteLesRequetesAuServiceConventionDeStage() {
        when(demandeRepository.rechercher(
                eq("Convention de stage"), anyList(), anyString(), any(), any(), anyString()))
                .thenReturn(java.util.List.of());

        stageService.listerDemandes(new ma.universite.gestion_scolarite.dto.FiltreDemandeForm());

        verify(demandeRepository).rechercher(
                eq("Convention de stage"), anyList(), anyString(), any(), any(), anyString());
    }
}
