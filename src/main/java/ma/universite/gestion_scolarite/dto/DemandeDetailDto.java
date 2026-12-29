package ma.universite.gestion_scolarite.dto;

import java.time.LocalDateTime;
import java.util.List;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;

public record DemandeDetailDto(
        Long id,
        String referenceSuivi,
        String nom,
        String prenom,
        String email,
        String numeroApogee,
        String cin,
        String filiere,
        String typeDocument,
        LocalDateTime dateSoumission,
        EtatDemande etat,
        String motifRefus,
        LocalDateTime dateDecision,
        List<InformationDto> informations,
        List<PieceJointeDto> piecesJointes,
        boolean emailEnvoye,
        String erreurEmail
) {

    public record InformationDto(
            String nomChamp,
            String valeur
    ) {
    }

    public record PieceJointeDto(
            Long id,
            String nomFichier,
            String categorie,
            String typeMime,
            LocalDateTime dateDepot
    ) {
    }

    public static DemandeDetailDto depuis(
            Demande demande,
            List<InformationDto> informations,
            List<PieceJointeDto> piecesJointes) {

        return new DemandeDetailDto(
                demande.getId(),
                demande.getReferenceSuivi(),
                demande.getEtudiant().getNom(),
                demande.getEtudiant().getPrenom(),
                demande.getEtudiant().getEmail(),
                demande.getEtudiant().getNumeroApogee(),
                demande.getEtudiant().getCin(),
                demande.getEtudiant().getFiliere(),
                demande.getTypeDocument().getLibelle(),
                demande.getDateSoumission(),
                demande.getEtat(),
                demande.getMotifRefus(),
                demande.getDateDecision(),
                informations,
                piecesJointes,
                demande.isEmailEnvoye(),
                demande.getErreurEmail()
        );
    }


}