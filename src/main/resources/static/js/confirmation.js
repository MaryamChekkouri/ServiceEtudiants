
document.addEventListener("DOMContentLoaded", () => {

    const contenu = sessionStorage.getItem(
        "confirmationDemande"
    );

    if (!contenu) {
        document.getElementById("aucuneConfirmation")
            .hidden = false;
        return;
    }

    let demande;

    try {
        demande = JSON.parse(contenu);
    } catch {
        document.getElementById("aucuneConfirmation")
            .hidden = false;
        return;
    }

    if (!demande.referenceSuivi || !demande.etat) {
        document.getElementById("aucuneConfirmation")
            .hidden = false;
        return;
    }

    document.getElementById("referenceSuivi")
        .textContent = demande.referenceSuivi;

    const boutonSuivi = document.getElementById(
        "suivreApresConfirmation"
    );

    if (boutonSuivi) {

        boutonSuivi.addEventListener("click", () => {

            try {
                sessionStorage.setItem(
                    "referenceSuiviAConsulter",
                    demande.referenceSuivi
                );
            } catch (e) {
                // Le bouton reste fonctionnel
                // même si sessionStorage est indisponible.
            }
        });

    }

    document.getElementById("documentDemande")
        .textContent = demande.document || "Document administratif";

    document.getElementById("statutDemande")
        .textContent = demande.etat.replaceAll("_", " ");

    document.getElementById("confirmation")
        .hidden = false;
});
