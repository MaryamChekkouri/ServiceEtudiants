package ma.universite.gestion_scolarite.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ma.universite.gestion_scolarite.dto.DemandeDetailDto;
import ma.universite.gestion_scolarite.dto.DemandeHistoriqueDto;
import ma.universite.gestion_scolarite.dto.DemandeListeDto;
import ma.universite.gestion_scolarite.dto.FiltreDemandeForm;
import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.repository.DemandeRepository;
import ma.universite.gestion_scolarite.repository.InformationSupplementaireRepository;
import ma.universite.gestion_scolarite.repository.PieceJointeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StageService {

    private static final String NOM_SERVICE = "Convention de stage";

    private final DemandeRepository demandeRepository;
    private final InformationSupplementaireRepository informationRepository;
    private final PieceJointeRepository pieceJointeRepository;
    private final PdfConventionStageService pdfConventionService;
    private final EmailEtudiantService emailEtudiantService;

    public StageService(DemandeRepository demandeRepository,
                        InformationSupplementaireRepository informationRepository,
                        PieceJointeRepository pieceJointeRepository,
                        PdfConventionStageService pdfConventionService,
                        EmailEtudiantService emailEtudiantService) {
        this.demandeRepository = demandeRepository;
        this.informationRepository = informationRepository;
        this.pieceJointeRepository = pieceJointeRepository;
        this.pdfConventionService = pdfConventionService;
        this.emailEtudiantService = emailEtudiantService;
    }

    @Transactional(readOnly = true)
    public List<DemandeListeDto> listerDemandes(FiltreDemandeForm filtre) {
        List<EtatDemande> etats = filtre.getEtat() == null
                ? List.of(EtatDemande.values())
                : List.of(filtre.getEtat());
        return rechercher(filtre, etats).stream().map(DemandeListeDto::depuis).toList();
    }

    @Transactional(readOnly = true)
    public List<DemandeHistoriqueDto> listerHistorique(FiltreDemandeForm filtre) {
        List<EtatDemande> etats = filtre.getEtat() == null
                || filtre.getEtat() == EtatDemande.EN_ATTENTE
                ? List.of(EtatDemande.ACCEPTEE, EtatDemande.REFUSEE)
                : List.of(filtre.getEtat());
        return rechercher(filtre, etats).stream().map(DemandeHistoriqueDto::depuis).toList();
    }

    private List<Demande> rechercher(FiltreDemandeForm filtre, List<EtatDemande> etats) {
        LocalDate debut = filtre.getDateDebut() == null
                ? LocalDate.of(2000, 1, 1) : filtre.getDateDebut();
        LocalDate fin = filtre.getDateFin() == null
                ? LocalDate.of(2999, 12, 31) : filtre.getDateFin();
        if (fin.isBefore(debut)) {
            throw new IllegalArgumentException(
                    "La date de fin du filtre doit être postérieure à la date de début.");
        }
        return demandeRepository.rechercher(
                NOM_SERVICE, etats, nettoyer(filtre.getType()),
                debut.atStartOfDay(), fin.plusDays(1).atStartOfDay(),
                nettoyer(filtre.getRecherche()));
    }

    private String nettoyer(String valeur) {
        return valeur == null ? "" : valeur.trim();
    }

    @Transactional(readOnly = true)
    public DemandeDetailDto trouverDetail(Long id) {
        Demande demande = trouverDemande(id);
        var informations = informationRepository.findByDemande_Id(id).stream()
                .map(info -> new DemandeDetailDto.InformationDto(
                        info.getNomChamp(), info.getValeur()))
                .toList();
        var piecesJointes = pieceJointeRepository.findByDemande_Id(id).stream()
                .map(piece -> new DemandeDetailDto.PieceJointeDto(
                        piece.getId(), piece.getNomFichier(), piece.getCategorie(),
                        piece.getTypeMime(), piece.getDateDepot()))
                .toList();
        return DemandeDetailDto.depuis(demande, informations, piecesJointes);
    }

    @Transactional(readOnly = true)
    public byte[] telechargerConvention(Long id) {
        Demande demande = trouverDemande(id);
        if (demande.getEtat() == EtatDemande.EN_ATTENTE) {
            return pdfConventionService.construireApercu(demande);
        }
        if (demande.getEtat() == EtatDemande.REFUSEE) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "La convention n'est pas disponible pour une demande refusée.");
        }
        return pdfConventionService.telechargerPdf(demande);
    }

    @Transactional
    public void accepterDemande(Long id) {
        Demande demande = trouverDemande(id);
        verifierEnAttente(demande);
        demande.setDateDecision(LocalDateTime.now());
        demande.setCheminPdf(pdfConventionService.genererPdf(demande));
        demande.setEtat(EtatDemande.ACCEPTEE);
        demande.setMotifRefus(null);
        demandeRepository.save(demande);
        envoyerDecision(demande);
    }

    @Transactional
    public void refuserDemande(Long id, String motif) {
        if (motif == null || motif.isBlank()) {
            throw new IllegalArgumentException("Le motif du refus est obligatoire.");
        }
        Demande demande = trouverDemande(id);
        verifierEnAttente(demande);
        demande.setEtat(EtatDemande.REFUSEE);
        demande.setMotifRefus(motif.trim());
        demande.setDateDecision(LocalDateTime.now());
        demandeRepository.save(demande);
        envoyerDecision(demande);
    }

    @Transactional
    public boolean renvoyerEmail(Long id) {
        Demande demande = trouverDemande(id);
        if (demande.getEtat() == EtatDemande.EN_ATTENTE) {
            throw new IllegalStateException("La demande n'a pas encore été traitée.");
        }
        if (demande.isEmailEnvoye()) {
            throw new IllegalStateException("L'e-mail a déjà été envoyé avec succès.");
        }
        return envoyerDecision(demande);
    }

    private boolean envoyerDecision(Demande demande) {
        try {
            emailEtudiantService.envoyerDecision(demande);
            demande.setEmailEnvoye(true);
            demande.setErreurEmail(null);
        } catch (MailException | jakarta.mail.MessagingException | IllegalStateException e) {
            demande.setEmailEnvoye(false);
            demande.setErreurEmail(e.getMessage());
        }
        demandeRepository.save(demande);
        return demande.isEmailEnvoye();
    }

    @Transactional(readOnly = true)
    public long compterTotal() {
        return demandeRepository.countByTypeDocument_Service_Nom(NOM_SERVICE);
    }

    @Transactional(readOnly = true)
    public long compterEnAttente() {
        return compter(EtatDemande.EN_ATTENTE);
    }

    @Transactional(readOnly = true)
    public long compterAcceptees() {
        return compter(EtatDemande.ACCEPTEE);
    }

    @Transactional(readOnly = true)
    public long compterRefusees() {
        return compter(EtatDemande.REFUSEE);
    }

    private long compter(EtatDemande etat) {
        return demandeRepository.countByTypeDocument_Service_NomAndEtat(NOM_SERVICE, etat);
    }

    private Demande trouverDemande(Long id) {
        return demandeRepository.findByIdAndTypeDocument_Service_Nom(id, NOM_SERVICE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Demande de convention de stage introuvable."));
    }

    private void verifierEnAttente(Demande demande) {
        if (demande.getEtat() != EtatDemande.EN_ATTENTE) {
            throw new IllegalStateException("Cette demande a déjà été traitée.");
        }
    }
}
