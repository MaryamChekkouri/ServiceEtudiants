
document.addEventListener("DOMContentLoaded", () => {

    const sectionIdentification =
        document.getElementById("sectionIdentification");

    const sectionCode =
        document.getElementById("sectionCode");

    const sectionResultat =
        document.getElementById("sectionResultat");

    const messageSuivi =
        document.getElementById("messageSuivi");

    function afficherMessage(texte, erreur = false) {
        messageSuivi.className = erreur
            ? "alert alert-danger mt-3"
            : "alert alert-info mt-3";

        messageSuivi.textContent = texte;
        messageSuivi.hidden = false;
    }

    async function envoyer(route, donnees) {

        const headers = {
            "Content-Type": "application/json"
        };

        const csrf = document.querySelector(
            'meta[name="_csrf"]'
        );

        const csrfHeader = document.querySelector(
            'meta[name="_csrf_header"]'
        );

        if (csrf?.content && csrfHeader?.content) {
            headers[csrfHeader.content] = csrf.content;
        }

        const response = await fetch(route, {
            method: "POST",
            headers,
            credentials: "same-origin",
            body: JSON.stringify(donnees)
        });

        if (!response.ok) {
            throw new Error(
                `La requête a échoué (HTTP ${response.status})`
            );
        }

        return response.json();
    }

    function afficherResultat(data) {

        sectionIdentification.hidden = true;
        sectionCode.hidden = true;
        sectionResultat.hidden = false;
        messageSuivi.hidden = true;

        document.getElementById("resultReference")
            .textContent = data.referenceSuivi;

        const statut = document.getElementById("resultStatut");

        statut.textContent = data.etat.replaceAll("_", " ");

        const couleurs = {
            EN_ATTENTE: "text-bg-warning",
            ACCEPTEE: "text-bg-success",
            REFUSEE: "text-bg-danger"
        };

        statut.className =
            "badge " + (couleurs[data.etat] || "text-bg-secondary");

        document.getElementById("resultDate").textContent =
            data.dateSoumission
                ? new Date(data.dateSoumission).toLocaleString("fr-FR")
                : "-";

        const blocMotif = document.getElementById("blocMotif");

        blocMotif.hidden =
            data.etat !== "REFUSEE" || !data.motifRefus;

        document.getElementById("resultMotif")
            .textContent = data.motifRefus || "";
    }

    document.getElementById("demanderCodeForm")
        .addEventListener("submit", async event => {

            event.preventDefault();

            const form = event.currentTarget;
            const bouton = form.querySelector("button");

            bouton.disabled = true;

            try {
                const data = await envoyer(
                    "/api/etudiant/suivi/demander-code",
                    {
                        referenceSuivi:
                            document.getElementById("reference").value.trim(),
                        email:
                            document.getElementById("email").value.trim()
                    }
                );

                sectionCode.hidden = false;

                afficherMessage(data.message);

            } catch (error) {
                afficherMessage(error.message, true);
            } finally {
                bouton.disabled = false;
            }
        });

    document.getElementById("verifierCodeForm")
        .addEventListener("submit", async event => {

            event.preventDefault();

            const form = event.currentTarget;
            const bouton = form.querySelector("button");

            bouton.disabled = true;

            try {
                const resultat = await envoyer(
                    "/api/etudiant/suivi/verifier-code",
                    {
                        referenceSuivi:
                            document.getElementById("reference").value.trim(),
                        email:
                            document.getElementById("email").value.trim(),
                        code:
                            document.getElementById("code").value.trim()
                    }
                );

                afficherResultat(resultat);

            } catch (error) {
                afficherMessage(
                    "Code invalide, expiré ou problème de connexion. " +
                    error.message,
                    true
                );
            } finally {
                bouton.disabled = false;
            }
        });

    // Si une session vérifiée existe déjà, afficher son état.
    fetch("/api/etudiant/suivi/etat", {
        credentials: "same-origin"
    })
        .then(response => {
            if (!response.ok) return null;
            return response.json();
        })
        .then(data => {
            if (data) afficherResultat(data);
        })
        .catch(() => {});
});
