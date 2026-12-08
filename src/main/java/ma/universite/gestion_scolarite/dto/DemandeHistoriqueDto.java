package ma.universite.gestion_scolarite.dto;

import java.time.LocalDateTime;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;

public record DemandeHistoriqueDto(
        Long id,
        String referenceSuivi,
        String email,
        String numeroApogee,
        String typeDocument,
        EtatDemande etat,
        String motifRefus,
        LocalDateTime dateSoumission,
        LocalDateTime dateDecision) {

    public static DemandeHistoriqueDto depuis(Demande demande) {
        return new DemandeHistoriqueDto(
                demande.getId(),
                demande.getReferenceSuivi(),
                demande.getEtudiant().getEmail(),
                demande.getEtudiant().getNumeroApogee(),
                demande.getTypeDocument().getLibelle(),
                demande.getEtat(),
                demande.getMotifRefus(),
                demande.getDateSoumission(),
                demande.getDateDecision()
        );
    }
}