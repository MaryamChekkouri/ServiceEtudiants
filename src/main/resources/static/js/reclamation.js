
document.addEventListener("DOMContentLoaded", async () => {

    const espace = document.getElementById("espaceReclamation");
    const accesRefuse = document.getElementById("accesRefuse");

    const formulaire = document.getElementById("reclamationForm");
    const motifSelect = document.getElementById("motif");
    const messageInput = document.getElementById("message");
    const resultat = document.getElementById("resultatReclamation");
    const historique = document.getElementById("historiqueReclamations");

    let statutDemande = null;

    const csrfToken = document.querySelector('meta[name="_csrf"]');
    const csrfHeader = document.querySelector(
        'meta[name="_csrf_header"]'
    );

    function afficherMessage(texte, erreur = false) {
        resultat.className = erreur
            ? "alert alert-danger mt-3"
            : "alert alert-success mt-3";

        resultat.textContent = texte;
        resultat.hidden = false;
    }

    function ligneHistorique(reclamation) {
        const carte = document.createElement("div");
        carte.className = "border rounded p-3 mb-3";

        const titre = document.createElement("h3");
        titre.className = "h6";
        titre.textContent =
            `Réclamation n° ${reclamation.idReclamation}`;

        const statut = document.createElement("p");
        statut.textContent =
            `Statut : ${reclamation.statut.replaceAll("_", " ")}`;

        const motif = document.createElement("p");
        motif.textContent = `Motif : ${reclamation.motif}`;

        const message = document.createElement("p");
        message.textContent = `Message : ${reclamation.message}`;

        carte.append(titre, statut, motif, message);

        if (reclamation.reponse) {
            const reponse = document.createElement("p");
            reponse.textContent =
                `Réponse de l'administration : ${reclamation.reponse}`;
            carte.appendChild(reponse);
        }

        return carte;
    }

    async function chargerHistorique() {
        const response = await fetch(
            "/api/etudiant/reclamations",
            { credentials: "same-origin" }
        );

        if (!response.ok) {
            throw new Error("Impossible de charger l'historique.");
        }

        const reclamations = await response.json();

        historique.replaceChildren();

        if (reclamations.length === 0) {
            historique.textContent =
                "Aucune réclamation pour cette demande.";
            return;
        }

        reclamations.forEach(item => {
            historique.appendChild(ligneHistorique(item));
        });
    }

    // Vérifier la session de suivi
    try {
        const response = await fetch(
            "/api/etudiant/suivi/etat",
            { credentials: "same-origin" }
        );

        if (!response.ok) {
            accesRefuse.hidden = false;
            return;
        }

        const demande = await response.json();

        statutDemande = demande.etat;

        document.getElementById("referenceDemande")
            .textContent = demande.referenceSuivi;

        if (statutDemande === "REFUSEE") {
            motifSelect.add(new Option(
                "Contestation du refus", "REFUS"
            ));
        } else if (statutDemande === "EN_ATTENTE") {
            motifSelect.add(new Option(
                "Retard de traitement", "RETARD"
            ));
        } else {
            formulaire.hidden = true;
            afficherMessage(
                "Cette demande a été acceptée. " +
                "Aucune réclamation pour retard ou refus " +
                "ne peut être créée."
            );
        }

        espace.hidden = false;
        await chargerHistorique();

    } catch (error) {
        accesRefuse.hidden = false;
        return;
    }

    // Soumettre une réclamation
    formulaire.addEventListener("submit", async event => {

        event.preventDefault();

        const bouton = document.getElementById(
            "envoyerReclamation"
        );

        const headers = {
            "Content-Type": "application/json"
        };

        if (csrfToken?.content && csrfHeader?.content) {
            headers[csrfHeader.content] = csrfToken.content;
        }

        bouton.disabled = true;
        resultat.hidden = true;

        try {
            const response = await fetch(
                "/api/etudiant/reclamations",
                {
                    method: "POST",
                    headers: headers,
                    credentials: "same-origin",
                    body: JSON.stringify({
                        motif: motifSelect.value,
                        message: messageInput.value.trim()
                    })
                }
            );

            if (!response.ok) {
                throw new Error(
                    `Erreur HTTP ${response.status}`
                );
            }

            const data = await response.json();

            afficherMessage(
                `Votre réclamation n°${data.idReclamation} ` +
                "a été enregistrée avec succès."
            );

            messageInput.value = "";

            await chargerHistorique();

        } catch (error) {
            afficherMessage(
                "Impossible d'enregistrer la réclamation : " +
                error.message,
                true
            );
        } finally {
            bouton.disabled = false;
        }
    });
});
