
package ma.universite.gestion_scolarite.service;

import ma.universite.gestion_scolarite.dto.*;
import ma.universite.gestion_scolarite.entity.*;
import ma.universite.gestion_scolarite.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReclamationService {

    private final ReclamationRepository reclamationRepository;
    private final DemandeRepository demandeRepository;

    public ReclamationService(
            ReclamationRepository reclamationRepository,
            DemandeRepository demandeRepository) {

        this.reclamationRepository = reclamationRepository;
        this.demandeRepository = demandeRepository;
    }

    @Transactional
    public ReclamationResponse creer(
            Long idDemande,
            CreationReclamationRequest request) {

        Demande demande = demandeRepository.findById(idDemande)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Demande introuvable"
                ));

        MotifReclamation motif = request.motif();

        if (motif == MotifReclamation.REFUS &&
                demande.getEtat() != EtatDemande.REFUSEE) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La demande n'est pas refusée"
            );
        }

        if (motif == MotifReclamation.RETARD &&
                demande.getEtat() != EtatDemande.EN_ATTENTE) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La demande n'est pas en attente"
            );
        }

        Reclamation reclamation = new Reclamation();

        reclamation.setMotif(motif);
        reclamation.setMessage(request.message().trim());
        reclamation.setStatut(StatutReclamation.EN_ATTENTE);
        reclamation.setDateCreation(LocalDateTime.now());
        reclamation.setIdDemande(idDemande);

        Reclamation sauvegardee =
                reclamationRepository.save(reclamation);

        return convertir(sauvegardee);
    }

    @Transactional(readOnly = true)
    public List<ReclamationResponse> consulter(Long idDemande) {

        return reclamationRepository
                .findAllByIdDemandeOrderByDateCreationDesc(idDemande)
                .stream()
                .map(this::convertir)
                .toList();
    }

    private ReclamationResponse convertir(Reclamation reclamation) {

        return new ReclamationResponse(
                reclamation.getIdReclamation(),
                reclamation.getMotif().name(),
                reclamation.getMessage(),
                reclamation.getStatut().name(),
                reclamation.getReponse(),
                reclamation.getDateCreation()
        );
    }
}
