
package ma.universite.gestion_scolarite.service;

import java.time.LocalDateTime;
import java.util.List;

import ma.universite.gestion_scolarite.dto.DemandeListeDto;
import ma.universite.gestion_scolarite.dto.DemandeDetailDto;
import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;



import ma.universite.gestion_scolarite.repository.DemandeRepository;
import ma.universite.gestion_scolarite.repository.InformationSupplementaireRepository;
import ma.universite.gestion_scolarite.repository.PieceJointeRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import ma.universite.gestion_scolarite.dto.DemandeHistoriqueDto;
import ma.universite.gestion_scolarite.dto.FiltreDemandeForm;
@Service
public class AttestationService {

    private static final String NOM_SERVICE = "Attestations";

    private final DemandeRepository demandeRepository;
    private final InformationSupplementaireRepository informationRepository;
    private final PieceJointeRepository pieceJointeRepository;
    private final PdfAttestationService pdfAttestationService;
    private final EmailEtudiantService emailEtudiantService;

    public AttestationService(
            DemandeRepository demandeRepository,
            InformationSupplementaireRepository informationRepository,
            PieceJointeRepository pieceJointeRepository,
            PdfAttestationService pdfAttestationService,
            EmailEtudiantService emailEtudiantService) {

        this.demandeRepository = demandeRepository;
        this.informationRepository = informationRepository;
        this.pieceJointeRepository = pieceJointeRepository;
        this.pdfAttestationService = pdfAttestationService;
        this.emailEtudiantService = emailEtudiantService;
    }

    @Transactional(readOnly = true)
    public List<DemandeListeDto> listerDemandes(FiltreDemandeForm filtre) {
        List<EtatDemande> etats = filtre.getEtat() == null
                ? List.of(EtatDemande.values())
                : List.of(filtre.getEtat());

        return rechercher(filtre, etats).stream()
                .map(DemandeListeDto::depuis)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DemandeHistoriqueDto> listerHistorique(FiltreDemandeForm filtre) {
        List<EtatDemande> etats =
                filtre.getEtat() == null || filtre.getEtat() == EtatDemande.EN_ATTENTE
                        ? List.of(EtatDemande.ACCEPTEE, EtatDemande.REFUSEE)
                        : List.of(filtre.getEtat());

        return rechercher(filtre, etats).stream()
                .map(DemandeHistoriqueDto::depuis)
                .toList();
    }

    private List<Demande> rechercher(FiltreDemandeForm filtre, List<EtatDemande> etats) {
        LocalDate debut = filtre.getDateDebut() != null
                ? filtre.getDateDebut() : LocalDate.of(2000, 1, 1);
        LocalDate fin = filtre.getDateFin() != null
                ? filtre.getDateFin() : LocalDate.of(2999, 12, 31);

        return demandeRepository.rechercher(
                NOM_SERVICE,
                etats,
                nettoyer(filtre.getType()),
                debut.atStartOfDay(),
                fin.plusDays(1).atStartOfDay(),
                nettoyer(filtre.getRecherche())
        );
    }

    private String nettoyer(String valeur) {
        return valeur == null ? "" : valeur.trim();
    }

    // Détail d'une demande
    @Transactional(readOnly = true)
    public DemandeDetailDto trouverDetail(Long id) {

        Demande demande = demandeRepository
                .findByIdAndTypeDocument_Service_Nom(id, NOM_SERVICE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande d'attestation introuvable"
                ));

        List<DemandeDetailDto.InformationDto> informations =
                informationRepository.findByDemande_Id(id)
                        .stream()
                        .map(info -> new DemandeDetailDto.InformationDto(
                                info.getNomChamp(),
                                info.getValeur()
                        ))
                        .toList();

        List<DemandeDetailDto.PieceJointeDto> piecesJointes =
                pieceJointeRepository.findByDemande_Id(id)
                        .stream()
                        .map(piece -> new DemandeDetailDto.PieceJointeDto(
                                piece.getId(),
                                piece.getNomFichier(),
                                piece.getCategorie(),
                                piece.getTypeMime(),
                                piece.getDateDepot()
                        ))
                        .toList();

        return DemandeDetailDto.depuis(
                demande,
                informations,
                piecesJointes
        );
    }

    // Refuser une demande
    @Transactional
    public void refuserDemande(Long id, String motif) {

        if (motif == null || motif.isBlank()) {
            throw new IllegalArgumentException(
                    "Le motif du refus est obligatoire."
            );
        }

        Demande demande = demandeRepository
                .findByIdAndTypeDocument_Service_Nom(id, NOM_SERVICE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande d'attestation introuvable"
                ));

        if (demande.getEtat() != EtatDemande.EN_ATTENTE) {
            throw new IllegalStateException(
                    "Cette demande a déjà été traitée."
            );
        }

        demande.setEtat(EtatDemande.REFUSEE);
        demande.setMotifRefus(motif.trim());
        demande.setDateDecision(LocalDateTime.now());

        demandeRepository.save(demande);

        envoyerEtEnregistrerEmail(demande);
    }

    // Accepter une demande
    @Transactional
    public void accepterDemande(Long id) {

        Demande demande = demandeRepository
                .findByIdAndTypeDocument_Service_Nom(id, NOM_SERVICE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande d'attestation introuvable"
                ));

        if (demande.getEtat() != EtatDemande.EN_ATTENTE) {
            throw new IllegalStateException(
                    "Cette demande a déjà été traitée."
            );
        }

        // 1. Enregistrer la date de décision
        demande.setDateDecision(LocalDateTime.now());

        // 2. Générer le PDF
        String cheminPdf = pdfAttestationService.genererPdf(demande);

        // 3. Enregistrer le chemin du PDF
        demande.setCheminPdf(cheminPdf);

        // 4. Accepter la demande
        demande.setEtat(EtatDemande.ACCEPTEE);
        demande.setMotifRefus(null);

        demandeRepository.save(demande);

        // 5. Envoyer l'email
        envoyerEtEnregistrerEmail(demande);
    }

    // Envoyer et enregistrer le résultat de l'email
    private boolean envoyerEtEnregistrerEmail(Demande demande) {

        try {

            emailEtudiantService.envoyerDecision(demande);

            demande.setEmailEnvoye(true);
            demande.setErreurEmail(null);

        } catch (Exception e) {

            demande.setEmailEnvoye(false);
            demande.setErreurEmail(e.getMessage());

        }

        demandeRepository.save(demande);

        return demande.isEmailEnvoye();
    }

    // Renvoyer l'email
    @Transactional
    public boolean renvoyerEmail(Long id) {

        Demande demande = demandeRepository
                .findByIdAndTypeDocument_Service_Nom(id, NOM_SERVICE)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande d'attestation introuvable"
                ));

        if (demande.getEtat() == EtatDemande.EN_ATTENTE) {
            throw new IllegalStateException(
                    "La demande n'a pas encore été traitée."
            );
        }

        if (demande.isEmailEnvoye()) {
            throw new IllegalStateException(
                    "L'email a déjà été envoyé avec succès."
            );
        }

        return envoyerEtEnregistrerEmail(demande);
    }


    @Transactional(readOnly = true)
    public long compterTotal() {
        return demandeRepository.countByTypeDocument_Service_Nom(NOM_SERVICE);
    }

    @Transactional(readOnly = true)
    public long compterEnAttente() {
        return demandeRepository.countByTypeDocument_Service_NomAndEtat(
                NOM_SERVICE, EtatDemande.EN_ATTENTE
        );
    }

    @Transactional(readOnly = true)
    public long compterAcceptees() {
        return demandeRepository.countByTypeDocument_Service_NomAndEtat(
                NOM_SERVICE, EtatDemande.ACCEPTEE
        );
    }

    @Transactional(readOnly = true)
    public long compterRefusees() {
        return demandeRepository.countByTypeDocument_Service_NomAndEtat(
                NOM_SERVICE, EtatDemande.REFUSEE
        );
    }


}
