package ma.universite.gestion_scolarite.service;

import java.time.LocalDateTime;
import java.util.List;

import ma.universite.gestion_scolarite.dto.ReclamationDto;
import ma.universite.gestion_scolarite.entity.Notification;
import ma.universite.gestion_scolarite.entity.Reclamation;
import ma.universite.gestion_scolarite.entity.StatutEnvoi;
import ma.universite.gestion_scolarite.entity.StatutReclamation;
import ma.universite.gestion_scolarite.entity.TypeNotification;
import ma.universite.gestion_scolarite.repository.AdministrateurRepository;
import ma.universite.gestion_scolarite.repository.NotificationRepository;
import ma.universite.gestion_scolarite.repository.ReclamationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ReclamationReleveService {

    private static final String NOM_SERVICE = "Relevé de notes";

    private final ReclamationRepository reclamationRepository;
    private final NotificationRepository notificationRepository;
    private final AdministrateurRepository administrateurRepository;
    private final EmailEtudiantService emailEtudiantService;
    private final PieceJointeReponseService pieceReponseService;
    private final EmailReclamationAvecPieceService emailPieceService;

    @org.springframework.beans.factory.annotation.Autowired
    public ReclamationReleveService(ReclamationRepository reclamationRepository,
                                   NotificationRepository notificationRepository,
                                   AdministrateurRepository administrateurRepository,
                                   EmailEtudiantService emailEtudiantService,
            PieceJointeReponseService pieceReponseService,
            EmailReclamationAvecPieceService emailPieceService) {
        this.reclamationRepository = reclamationRepository;
        this.notificationRepository = notificationRepository;
        this.administrateurRepository = administrateurRepository;
        this.emailEtudiantService = emailEtudiantService;
        this.pieceReponseService = pieceReponseService;
        this.emailPieceService = emailPieceService;
    }

    // Compatibilité avec les tests unitaires existants (sans composant de pièces jointes).
    public ReclamationReleveService(ReclamationRepository reclamationRepository,
            NotificationRepository notificationRepository,
            AdministrateurRepository administrateurRepository,
            EmailEtudiantService emailEtudiantService) {
        this(reclamationRepository, notificationRepository, administrateurRepository,
                emailEtudiantService, null, null);
    }

    @Transactional(readOnly = true)
    public List<ReclamationDto> lister() {
        return reclamationRepository
                .findByDemande_TypeDocument_Service_NomOrderByDateCreationDesc(NOM_SERVICE)
                .stream().map(ReclamationDto::depuis).toList();
    }

    @Transactional(readOnly = true)
    public ReclamationDto trouver(Long id) {
        return ReclamationDto.depuis(chercher(id));
    }

    @Transactional(readOnly = true)
    public boolean emailEnEchec(Long id) {
        return notificationRepository.findFirstByReclamation_IdOrderByIdDesc(id)
                .map(notification -> notification.getStatutEnvoi() == StatutEnvoi.ECHEC)
                .orElse(false);
    }

    @Transactional
    public boolean repondre(Long id, String reponse, String identifiantAdmin) {
        return repondre(id, reponse, identifiantAdmin, null);
    }

    @Transactional
    public boolean repondre(Long id, String reponse, String identifiantAdmin, MultipartFile pieceReponse) {
        if (reponse == null || reponse.isBlank()) {
            throw new IllegalArgumentException("La réponse est obligatoire.");
        }
        Reclamation reclamation = chercher(id);
        if (reclamation.getStatut() == StatutReclamation.TRAITEE) {
            throw new IllegalStateException("Cette réclamation a déjà été traitée.");
        }
        if (pieceReponse != null && !pieceReponse.isEmpty()) {
            if (pieceReponseService == null) throw new IllegalStateException("Service de pièces jointes non configuré.");
            pieceReponseService.enregistrer(reclamation, pieceReponse);
        }
        reclamation.setReponse(reponse.trim());
        reclamation.setDateReponse(LocalDateTime.now());
        reclamation.setStatut(StatutReclamation.TRAITEE);
        administrateurRepository.findByIdentifiant(identifiantAdmin)
                .ifPresent(reclamation::setAdministrateur);

        var demande = reclamation.getDemande();
        String contenu = "Bonjour " + demande.getEtudiant().getPrenom() + " "
                + demande.getEtudiant().getNom() + ",\n\n"
                + "Réponse à votre réclamation concernant la demande "
                + demande.getReferenceSuivi() + " :\n\n"
                + reclamation.getReponse()
                + "\n\nCordialement,\nService des relevés de notes.";
        return envoyer(new Notification(
                TypeNotification.REPONSE_RECLAMATION,
                demande.getEtudiant().getEmail(),
                "Réponse à votre réclamation - " + demande.getReferenceSuivi(),
                contenu,
                reclamation));
    }

    @Transactional
    public boolean renvoyerEmail(Long id) {
        chercher(id);
        Notification notification = notificationRepository
                .findFirstByReclamation_IdOrderByIdDesc(id)
                .filter(n -> n.getStatutEnvoi() == StatutEnvoi.ECHEC)
                .orElseThrow(() -> new IllegalStateException("Aucun e-mail à renvoyer."));
        return envoyer(notification);
    }

    private boolean envoyer(Notification notification) {
        notification.setTentativesEnvoi(notification.getTentativesEnvoi() + 1);
        try {
            var reclamation = notification.getReclamation();
            if (reclamation != null && reclamation.getPieceReponseFichier() != null) {
                if (pieceReponseService == null) throw new IllegalStateException("Service de pièces jointes non configuré.");
                var chemin = pieceReponseService.cheminPourEmail(reclamation);
                if (emailPieceService == null) throw new IllegalStateException("Envoi de pièce jointe non configuré.");
                emailPieceService.envoyerMessageAvecPiece(
                        notification.getDestinataire(), notification.getObjet(),
                        notification.getContenu(), chemin, reclamation.getPieceReponseNom());
            } else {
                emailEtudiantService.envoyerMessage(
                        notification.getDestinataire(), notification.getObjet(), notification.getContenu());
            }
            notification.setStatutEnvoi(StatutEnvoi.ENVOYE);
            notification.setDateEnvoi(LocalDateTime.now());
            notification.setErreur(null);
        } catch (MailException | jakarta.mail.MessagingException e) {
            notification.setStatutEnvoi(StatutEnvoi.ECHEC);
            notification.setErreur(e.getMessage());
        }
        notificationRepository.save(notification);
        return notification.getStatutEnvoi() == StatutEnvoi.ENVOYE;
    }

    private Reclamation chercher(Long id) {
        return reclamationRepository
                .findByIdAndDemande_TypeDocument_Service_Nom(id, NOM_SERVICE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Réclamation introuvable."));
    }
}
