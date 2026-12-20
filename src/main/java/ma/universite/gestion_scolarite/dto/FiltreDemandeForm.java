package ma.universite.gestion_scolarite.dto;

import java.time.LocalDate;

import ma.universite.gestion_scolarite.entity.EtatDemande;
import org.springframework.format.annotation.DateTimeFormat;

public class FiltreDemandeForm {

    private String type;
    private EtatDemande etat;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateDebut;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFin;

    private String recherche;

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public EtatDemande getEtat() { return etat; }
    public void setEtat(EtatDemande etat) { this.etat = etat; }

    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }

    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate dateFin) { this.dateFin = dateFin; }

    public String getRecherche() { return recherche; }
    public void setRecherche(String recherche) { this.recherche = recherche; }
}