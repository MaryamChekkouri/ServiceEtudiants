
document.addEventListener("DOMContentLoaded", () => {

    const sectionIdentification =
        document.getElementById("sectionIdentification");

    const sectionCode =
        document.getElementById("sectionCode");

    const sectionResultat =
        document.getElementById("sectionResultat");

    const listeDemandes =
        document.getElementById("listeDemandes");

    const messageSuivi =
        document.getElementById("messageSuivi");

    const csrf = document.querySelector(
        'meta[name="_csrf"]'
    );

    const csrfHeader = document.querySelector(
        'meta[name="_csrf_header"]'
    );

    function afficherMessage(texte, erreur = false) {
        messageSuivi.className = erreur
            ? "alert alert-danger mt-3"
            : "alert alert-info mt-3";

        messageSuivi.textContent = texte;
        messageSuivi.hidden = false;
    }

    function informationsEtudiant() {
        return {
            referenceSuivi:
                document.getElementById("reference").value.trim(),

            email:
                document.getElementById("email").value.trim(),

            numeroApogee:
                document.getElementById("apogee").value.trim(),

            cin:
                document.getElementById("cin").value.trim()
        };
    }

    async function envoyer(route, donnees) {

        const headers = {
            "Content-Type": "application/json"
        };

        if (csrf?.content && csrfHeader?.content) {
            headers[csrfHeader.content] = csrf.content;
        }

        const response = await fetch(route, {
            method: "POST",
            headers: headers,
            credentials: "same-origin",
            body: JSON.stringify(donnees)
        });

        if (!response.ok) {
            throw new Error(
                `Erreur HTTP ${response.status}`
            );
        }

        return response.json();
    }

    function creerTexte(tag, texte, classe = "") {
        const element = document.createElement(tag);

        element.textContent = texte;

        if (classe) {
            element.className = classe;
        }

        return element;
    }

    function creerCarteDemande(demande) {

        const carte = document.createElement("article");
        carte.className = "border rounded p-3 mb-3";

        const entete = document.createElement("div");
        entete.className =
            "d-flex justify-content-between " +
            "align-items-center flex-wrap gap-2 mb-2";

        entete.appendChild(
            creerTexte(
                "h3",
                demande.document,
                "h6 mb-0"
            )
        );

        const couleurs = {
            EN_ATTENTE: "text-bg-warning",
            ACCEPTEE: "text-bg-success",
            REFUSEE: "text-bg-danger"
        };

        const statut = creerTexte(
            "span",
            demande.etat.replaceAll("_", " "),
            "badge " +
            (couleurs[demande.etat] || "text-bg-secondary")
        );

        entete.appendChild(statut);
        carte.appendChild(entete);

        carte.appendChild(
            creerTexte(
                "p",
                "Référence : " + demande.referenceSuivi,
                "mb-2"
            )
        );

        const date = demande.dateSoumission
            ? new Date(demande.dateSoumission)
                .toLocaleString("fr-FR")
            : "-";

        carte.appendChild(
            creerTexte(
                "p",
                "Date de soumission : " + date,
                "mb-2"
            )
        );

        if (demande.etat === "REFUSEE"
            && demande.motifRefus) {

            carte.appendChild(
                creerTexte(
                    "p",
                    "Motif du refus : " + demande.motifRefus,
                    "text-danger"
                )
            );
        }

        // Sélection de la demande pour les réclamations.
        const bouton = document.createElement("button");

        bouton.type = "button";
        bouton.className =
            "btn btn-sm btn-outline-primary mt-2";

        bouton.textContent =
            "Consulter les réclamations";

        bouton.addEventListener("click", async () => {

            bouton.disabled = true;

            try {
                await envoyer(
                    "/api/etudiant/suivi/selectionner-demande",
                    {
                        idDemande: demande.idDemande
                    }
                );

                window.location.assign("/reclamation");

            } catch (error) {
                afficherMessage(
                    "Impossible de sélectionner la demande. " +
                    error.message,
                    true
                );

                bouton.disabled = false;
            }
        });

        carte.appendChild(bouton);

        return carte;
    }

    async function chargerDemandes() {

        const response = await fetch(
            "/api/etudiant/suivi/mes-demandes",
            {
                credentials: "same-origin",
                cache: "no-store"
            }
        );

        if (!response.ok) {
            throw new Error(
                `Impossible de charger les demandes ` +
                `(HTTP ${response.status})`
            );
        }

        const demandes = await response.json();

        listeDemandes.replaceChildren();

        sectionIdentification.hidden = true;
        sectionCode.hidden = true;
        sectionResultat.hidden = false;
        messageSuivi.hidden = true;

        if (demandes.length === 0) {

            listeDemandes.appendChild(
                creerTexte(
                    "p",
                    "Vous n'avez aucune demande enregistrée.",
                    "text-muted"
                )
            );

            return;
        }

        listeDemandes.appendChild(
            creerTexte(
                "p",
                `Nombre de demandes : ${demandes.length}`,
                "text-muted"
            )
        );

        demandes.forEach(demande => {
            listeDemandes.appendChild(
                creerCarteDemande(demande)
            );
        });
    }

    // Première étape : demande du code email.
    document.getElementById("demanderCodeForm")
        .addEventListener("submit", async event => {

            event.preventDefault();

            const bouton =
                event.currentTarget.querySelector("button");

            bouton.disabled = true;

            try {
                const resultat = await envoyer(
                    "/api/etudiant/suivi/demander-code",
                    informationsEtudiant()
                );

                sectionIdentification.hidden = true;
                sectionCode.hidden = false;

                afficherMessage(resultat.message);

            } catch (error) {
                afficherMessage(error.message, true);

            } finally {
                bouton.disabled = false;
            }
        });

    // Deuxième étape : vérification du code email.
    document.getElementById("verifierCodeForm")
        .addEventListener("submit", async event => {

            event.preventDefault();

            const bouton =
                event.currentTarget.querySelector("button");

            bouton.disabled = true;

            try {
                await envoyer(
                    "/api/etudiant/suivi/verifier-code",
                    {
                        ...informationsEtudiant(),
                        code:
                            document.getElementById("code")
                                .value.trim()
                    }
                );

                await chargerDemandes();

            } catch (error) {
                afficherMessage(
                    "Code invalide, expiré ou erreur de connexion. " +
                    error.message,
                    true
                );

            } finally {
                bouton.disabled = false;
            }
        });

    // Actualisation de toutes les demandes.
    document.getElementById("actualiserDemandes")
        .addEventListener("click", async event => {

            const bouton = event.currentTarget;
            bouton.disabled = true;

            try {
                await chargerDemandes();
            } catch (error) {
                afficherMessage(error.message, true);
            } finally {
                bouton.disabled = false;
            }
        });

    // Réutiliser la session si l'étudiant est vérifié.
    chargerDemandes().catch(() => {
        sectionResultat.hidden = true;
        sectionIdentification.hidden = false;
    });
});
