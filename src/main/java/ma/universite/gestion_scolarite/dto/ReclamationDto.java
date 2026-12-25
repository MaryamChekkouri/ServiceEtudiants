package ma.universite.gestion_scolarite.dto;

import java.time.LocalDateTime;
import ma.universite.gestion_scolarite.entity.Reclamation;
import ma.universite.gestion_scolarite.entity.StatutReclamation;

public record ReclamationDto(
        Long id, String motif, String message, StatutReclamation statut,
        String reponse, LocalDateTime dateCreation, Long idDemande,
        String referenceSuivi, String typeDocument, String etudiant,
        String numeroApogee, String email, String preuveNom, String pieceReponseNom) {

    public static ReclamationDto depuis(Reclamation r) {
        var demande = r.getDemande();
        var etudiant = demande.getEtudiant();

        return new ReclamationDto(
                r.getId(), r.getMotif().name(), r.getMessage(), r.getStatut(),
                r.getReponse(), r.getDateCreation(), demande.getId(),
                demande.getReferenceSuivi(), demande.getTypeDocument().getLibelle(),
                etudiant.getPrenom() + " " + etudiant.getNom(),
                etudiant.getNumeroApogee(), etudiant.getEmail(), r.getPreuveNom(), r.getPieceReponseNom());
    }
}