package ma.universite.gestion_scolarite.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import ma.universite.gestion_scolarite.dto.CreationReclamationRequest;
import ma.universite.gestion_scolarite.dto.CreationReclamationRequest.DemandeConcernee;
import ma.universite.gestion_scolarite.dto.ReclamationResponse;
import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.entity.Etudiant;
import ma.universite.gestion_scolarite.entity.MotifReclamation;
import ma.universite.gestion_scolarite.entity.Reclamation;
import ma.universite.gestion_scolarite.entity.StatutReclamation;
import ma.universite.gestion_scolarite.repository.DemandeRepository;
import ma.universite.gestion_scolarite.repository.EtudiantRepository;
import ma.universite.gestion_scolarite.repository.ReclamationRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReclamationService {

    private final ReclamationRepository reclamationRepository;
    private final DemandeRepository demandeRepository;
    private final EtudiantRepository etudiantRepository;
    private final PreuveReclamationService preuveService;

    public ReclamationService(
            ReclamationRepository reclamationRepository,
            DemandeRepository demandeRepository,
            EtudiantRepository etudiantRepository,
            PreuveReclamationService preuveService) {

        this.reclamationRepository = reclamationRepository;
        this.demandeRepository = demandeRepository;
        this.etudiantRepository = etudiantRepository;
        this.preuveService = preuveService;
    }

    /**
     * Crée une réclamation par demande indiquée, chacune avec son propre message.
     * Le motif est déduit de l'état de la demande :
     * en attente -> RETARD, refusée -> REFUS, acceptée -> pas de réclamation possible.
     * Une preuve (PDF, JPG, PNG) peut être jointe à un bloc dont la demande est refusée.
     * Si un seul bloc pose problème, rien n'est enregistré.
     *
     * @param preuves fichier joint par numéro de bloc (0, 1, 2...), peut être vide
     */
    @Transactional
    public List<ReclamationResponse> creer(CreationReclamationRequest request,
                                           Map<Integer, MultipartFile> preuves) {

        // 1. Vérifier l'identité, comme pour une demande.
        Etudiant etudiant = etudiantRepository
                .findByEmailAndNumeroApogeeAndCin(
                        request.email().trim().toLowerCase(Locale.ROOT),
                        request.numeroApogee().trim(),
                        request.cin().trim().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> erreur("Informations étudiantes incorrectes."));

        // 2. Contrôler chaque bloc avant de créer quoi que ce soit.
        Set<String> dejaVues = new HashSet<>();
        List<Demande> demandes = new ArrayList<>();
        List<MotifReclamation> motifs = new ArrayList<>();
        List<String> messages = new ArrayList<>();

        for (DemandeConcernee bloc : request.demandes()) {

            String reference = bloc.reference().trim().toUpperCase(Locale.ROOT);

            if (!dejaVues.add(reference)) {
                throw erreur("La référence " + reference + " est indiquée deux fois.");
            }

            Demande demande = demandeRepository.findByReferenceSuivi(reference)
                    .filter(d -> d.getEtudiant() != null
                            && d.getEtudiant().getId().equals(etudiant.getId()))
                    .orElseThrow(() -> erreur(
                            "La référence " + reference + " ne correspond à aucune de vos demandes."));

            MotifReclamation motif = motifPour(demande);

            MultipartFile preuve = preuves.get(demandes.size());
            if (preuve != null && !preuve.isEmpty()) {
                if (motif != MotifReclamation.REFUS) {
                    throw erreur("Une pièce jointe n'est possible que pour contester un refus ("
                            + reference + ").");
                }
                preuveService.valider(preuve);
            }

            boolean dejaOuverte = reclamationRepository
                    .findByDemande_IdOrderByDateCreationDesc(demande.getId())
                    .stream()
                    .anyMatch(r -> r.getStatut() != StatutReclamation.TRAITEE);

            if (dejaOuverte) {
                throw erreur("Une réclamation est déjà en cours pour la demande " + reference + ".");
            }

            demandes.add(demande);
            motifs.add(motif);
            messages.add(bloc.message().trim());
        }

        // 3. Créer une réclamation par demande.
        List<ReclamationResponse> creees = new ArrayList<>();

        for (int i = 0; i < demandes.size(); i++) {
            Demande demande = demandes.get(i);

            Reclamation reclamation = new Reclamation();
            reclamation.setMotif(motifs.get(i));
            reclamation.setMessage(messages.get(i));
            reclamation.setStatut(StatutReclamation.EN_ATTENTE);
            reclamation.setDemande(demande);

            MultipartFile preuve = preuves.get(i);
            if (preuve != null && !preuve.isEmpty()) {
                PreuveReclamationService.FichierStocke f = preuveService.stocker(preuve);
                reclamation.setPreuve(f.nomOriginal(), f.nomStocke(), f.typeMime());
            }

            Reclamation sauvegardee = reclamationRepository.save(reclamation);

            creees.add(new ReclamationResponse(
                    sauvegardee.getId(),
                    demande.getReferenceSuivi(),
                    demande.getTypeDocument().getLibelle(),
                    sauvegardee.getMotif().name(),
                    sauvegardee.getStatut().name(),
                    sauvegardee.getDateCreation()));
        }

        return creees;
    }

    private MotifReclamation motifPour(Demande demande) {
        if (demande.getEtat() == EtatDemande.EN_ATTENTE) {
            return MotifReclamation.RETARD;
        }
        if (demande.getEtat() == EtatDemande.REFUSEE) {
            return MotifReclamation.REFUS;
        }
        throw erreur("La demande " + demande.getReferenceSuivi()
                + " est déjà acceptée : aucune réclamation n'est possible.");
    }

    private ResponseStatusException erreur(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}