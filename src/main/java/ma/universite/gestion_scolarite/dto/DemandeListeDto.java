
package ma.universite.gestion_scolarite.dto;

import java.time.LocalDateTime;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;

/**
 * Données nécessaires à l'affichage d'une demande dans le tableau.
 */
public record DemandeListeDto(
        Long id,
        String referenceSuivi,
        String nomEtudiant,
        String prenomEtudiant,
        String numeroApogee,
        String email,
        String typeDocument,
        LocalDateTime dateSoumission,
        EtatDemande etat) {

    public static DemandeListeDto depuis(Demande demande) {
        return new DemandeListeDto(
                demande.getId(),
                demande.getReferenceSuivi(),
                demande.getEtudiant().getNom(),
                demande.getEtudiant().getPrenom(),
                demande.getEtudiant().getNumeroApogee(),
                demande.getEtudiant().getEmail(),
                demande.getTypeDocument().getLibelle(),
                demande.getDateSoumission(),
                demande.getEtat()
        );
    }
}
