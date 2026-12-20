package ma.universite.gestion_scolarite.service;

import java.util.List;
import java.util.Optional;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.Etudiant;
import ma.universite.gestion_scolarite.entity.MotifReclamation;
import ma.universite.gestion_scolarite.entity.Notification;
import ma.universite.gestion_scolarite.entity.Reclamation;
import ma.universite.gestion_scolarite.entity.StatutEnvoi;
import ma.universite.gestion_scolarite.entity.StatutReclamation;
import ma.universite.gestion_scolarite.entity.TypeDocument;
import ma.universite.gestion_scolarite.entity.TypeNotification;
import ma.universite.gestion_scolarite.repository.AdministrateurRepository;
import ma.universite.gestion_scolarite.repository.NotificationRepository;
import ma.universite.gestion_scolarite.repository.ReclamationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReclamationStageServiceTests {

    @Mock
    private ReclamationRepository reclamationRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private AdministrateurRepository administrateurRepository;
    @Mock
    private EmailEtudiantService emailEtudiantService;

    private ReclamationStageService reclamationService;
    private Reclamation reclamation;

    @BeforeEach
    void setUp() {
        reclamationService = new ReclamationStageService(
                reclamationRepository, notificationRepository,
                administrateurRepository, emailEtudiantService);

        Etudiant etudiant = new Etudiant();
        etudiant.setNom("Benali");
        etudiant.setPrenom("Sara");
        etudiant.setEmail("sara@example.test");
        etudiant.setNumeroApogee("A12345");

        TypeDocument typeDocument = new TypeDocument();
        typeDocument.setLibelle("Convention de stage");
        Demande demande = new Demande();
        demande.setId(8L);
        demande.setReferenceSuivi("STAGE-8");
        demande.setEtudiant(etudiant);
        demande.setTypeDocument(typeDocument);

        reclamation = new Reclamation();
        reclamation.setDemande(demande);
        reclamation.setMotif(MotifReclamation.RETARD);
        reclamation.setMessage("Je souhaite un suivi.");
        reclamation.setStatut(StatutReclamation.EN_ATTENTE);
    }

    @Test
    void listerNeRetourneQueLesReclamationsDuServiceStage() {
        when(reclamationRepository
                .findByDemande_TypeDocument_Service_NomOrderByDateCreationDesc("Convention de stage"))
                .thenReturn(List.of());

        assertTrue(reclamationService.lister().isEmpty());
        verify(reclamationRepository)
                .findByDemande_TypeDocument_Service_NomOrderByDateCreationDesc("Convention de stage");
    }

    @Test
    void repondreEnregistreLeStatutEtLaNotification() throws Exception {
        when(reclamationRepository.findByIdAndDemande_TypeDocument_Service_Nom(
                8L, "Convention de stage")).thenReturn(Optional.of(reclamation));

        assertTrue(reclamationService.repondre(8L, " Convention préparée ", "gestionnaire"));

        assertEquals(StatutReclamation.TRAITEE, reclamation.getStatut());
        assertEquals("Convention préparée", reclamation.getReponse());
        verify(notificationRepository).save(org.mockito.ArgumentMatchers.argThat(
                notification -> notification.getStatutEnvoi() == StatutEnvoi.ENVOYE));
    }

    @Test
    void laReponseResteEnregistreeSiLeMailEchoue() throws Exception {
        when(reclamationRepository.findByIdAndDemande_TypeDocument_Service_Nom(
                8L, "Convention de stage")).thenReturn(Optional.of(reclamation));
        doThrow(new MailSendException("SMTP indisponible"))
                .when(emailEtudiantService).envoyerMessage(
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString());

        assertFalse(reclamationService.repondre(8L, "Réponse", "gestionnaire"));

        assertEquals(StatutReclamation.TRAITEE, reclamation.getStatut());
        verify(notificationRepository).save(org.mockito.ArgumentMatchers.argThat(
                notification -> notification.getStatutEnvoi() == StatutEnvoi.ECHEC));
    }

    @Test
    void reponseVideEstRefuseeAvantAccesAuDepot() {
        assertThrows(IllegalArgumentException.class,
                () -> reclamationService.repondre(8L, " ", "gestionnaire"));
        verify(reclamationRepository, never())
                .findByIdAndDemande_TypeDocument_Service_Nom(8L, "Convention de stage");
    }

    @Test
    void uneReclamationDejaTraiteeNePeutPasRecevoirUneNouvelleReponse() {
        reclamation.setStatut(StatutReclamation.TRAITEE);
        when(reclamationRepository.findByIdAndDemande_TypeDocument_Service_Nom(
                8L, "Convention de stage")).thenReturn(Optional.of(reclamation));

        assertThrows(IllegalStateException.class,
                () -> reclamationService.repondre(8L, "Réponse", "gestionnaire"));
        verify(notificationRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void uneReclamationHorsServiceEstIntrouvable() {
        when(reclamationRepository.findByIdAndDemande_TypeDocument_Service_Nom(
                8L, "Convention de stage")).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> reclamationService.trouver(8L));
    }

    @Test
    void renvoyerEmailMetAJourLeStatutDeNotification() throws Exception {
        when(reclamationRepository.findByIdAndDemande_TypeDocument_Service_Nom(
                8L, "Convention de stage")).thenReturn(Optional.of(reclamation));
        Notification notification = new Notification(
                TypeNotification.REPONSE_RECLAMATION,
                "sara@example.test", "Suivi de convention", "Réponse", reclamation);
        notification.setStatutEnvoi(StatutEnvoi.ECHEC);
        notification.setTentativesEnvoi(1);
        when(notificationRepository.findFirstByReclamation_IdOrderByIdDesc(8L))
                .thenReturn(Optional.of(notification));

        assertTrue(reclamationService.renvoyerEmail(8L));

        assertEquals(StatutEnvoi.ENVOYE, notification.getStatutEnvoi());
        assertEquals(2, notification.getTentativesEnvoi());
    }
}
