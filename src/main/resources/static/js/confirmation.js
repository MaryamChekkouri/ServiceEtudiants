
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

    document.getElementById("documentDemande")
        .textContent = demande.document || "Document administratif";

    document.getElementById("statutDemande")
        .textContent = demande.etat.replaceAll("_", " ");

    document.getElementById("confirmation")
        .hidden = false;
});
