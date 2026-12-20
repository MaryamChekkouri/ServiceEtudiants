
document.addEventListener("DOMContentLoaded", () => {

    const sectionIdentification =
        document.getElementById("sectionIdentification");

    const sectionCode =
        document.getElementById("sectionCode");

    const sectionResultat =
        document.getElementById("sectionResultat");

    const listeDemandes =
        document.getElementById("listeDemandes");

    const message =
        document.getElementById("messageSuivi");

    const demandeCodeForm =
        document.getElementById("demanderCodeForm");

    const verifierCodeForm =
        document.getElementById("verifierCodeForm");

    let referenceCible = "";

    // Référence provenant de la confirmation.
    try {
        referenceCible = sessionStorage.getItem(
            "referenceSuiviAConsulter"
        ) || "";

        sessionStorage.removeItem(
            "referenceSuiviAConsulter"
        );
    } catch (e) {
        // Le suivi fonctionne même si le
        // stockage du navigateur est désactivé.
    }

    const ETATS = {
        EN_ATTENTE: {
            texte: "En attente",
            classe: "text-bg-warning"
        },
        ACCEPTEE: {
            texte: "Acceptée",
            classe: "text-bg-success"
        },
        REFUSEE: {
            texte: "Refusée",
            classe: "text-bg-danger"
        }
    };

    // =============================================
    // UTILITAIRES
    // =============================================

    function texte(tag, contenu, classe = "") {

        const element = document.createElement(tag);

        element.textContent = contenu;
        element.className = classe;

        return element;
    }

    function afficherMessage(type, contenu) {

        message.className = "alert mt-3 alert-" + type;
        message.textContent = contenu;
        message.hidden = false;
    }

    function headers() {

        const resultat = {
            "Content-Type": "application/json"
        };

        const token = document.querySelector(
            'meta[name="_csrf"]'
        );

        const header = document.querySelector(
            'meta[name="_csrf_header"]'
        );

        if (token?.content && header?.content) {
            resultat[header.content] = token.content;
        }

        return resultat;
    }

    async function envoyer(url, donnees) {

        const response = await fetch(url, {
            method: "POST",
            headers: headers(),
            credentials: "same-origin",
            body: JSON.stringify(donnees)
        });

        if (!response.ok) {
            throw new Error(
                "Erreur HTTP " + response.status
            );
        }

        return response.json();
    }

    function informationsEtudiant() {

        return {
            email:
                document.getElementById("email")
                    .value.trim(),

            numeroApogee:
                document.getElementById("apogee")
                    .value.trim(),

            cin:
                document.getElementById("cin")
                    .value.trim()
        };
    }

    function dateFr(valeur) {

        if (!valeur) {
            return "-";
        }

        return new Date(valeur)
            .toLocaleString("fr-FR");
    }

    // =============================================
    // CARTE D'UNE DEMANDE
    // =============================================

    function afficherCarte(demande) {

        const carte = document.createElement("article");

        carte.className =
            "border rounded-3 p-3 mb-3 bg-white";

        if (
            referenceCible &&
            demande.referenceSuivi
                .toUpperCase() === referenceCible.toUpperCase()
        ) {
            carte.classList.add(
                "border-primary",
                "border-2"
            );
        }

        const entete = document.createElement("div");

        entete.className =
            "d-flex justify-content-between " +
            "align-items-center flex-wrap gap-2";

        entete.appendChild(
            texte(
                "h3",
                demande.document,
                "h6 mb-0"
            )
        );

        const etat = ETATS[demande.etat] || {
            texte: demande.etat,
            classe: "text-bg-secondary"
        };

        entete.appendChild(
            texte(
                "span",
                etat.texte,
                "badge " + etat.classe
            )
        );

        carte.appendChild(entete);

        carte.appendChild(
            texte(
                "p",
                "Référence : " + demande.referenceSuivi,
                "small text-secondary mt-2 mb-1"
            )
        );

        carte.appendChild(
            texte(
                "p",
                "Envoyée le : " +
                dateFr(demande.dateSoumission),
                "small mb-1"
            )
        );

        if (demande.dateDecision) {

            carte.appendChild(
                texte(
                    "p",
                    "Décision le : " +
                    dateFr(demande.dateDecision),
                    "small mb-1"
                )
            );
        }

        if (demande.motifRefus) {

            carte.appendChild(
                texte(
                    "p",
                    "Motif du refus : " +
                    demande.motifRefus,
                    "alert alert-danger mt-2"
                )
            );
        }

        // Bouton de réclamation pour cette référence.
        if (demande.etat !== "ACCEPTEE") {

            const bouton = document.createElement("button");

            bouton.type = "button";

            bouton.className =
                "btn btn-outline-primary btn-sm mt-2";

            bouton.textContent =
                "Faire une réclamation";

            bouton.addEventListener("click", () => {

                try {
                    sessionStorage.setItem(
                        "referenceReclamation",
                        demande.referenceSuivi
                    );
                } catch (e) {
                    // Une saisie manuelle reste possible.
                }

                window.location.assign("/reclamation");
            });

            carte.appendChild(bouton);
        }

        return carte;
    }

    // =============================================
    // CHARGER TOUTES LES DEMANDES
    // =============================================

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
                "Erreur HTTP " + response.status
            );
        }

        const demandes = await response.json();

        listeDemandes.replaceChildren();

        sectionIdentification.hidden = true;
        sectionCode.hidden = true;
        sectionResultat.hidden = false;

        message.hidden = true;

        listeDemandes.appendChild(
            texte(
                "p",
                "Nombre de demandes : " + demandes.length,
                "text-secondary"
            )
        );

        if (demandes.length === 0) {

            listeDemandes.appendChild(
                texte(
                    "p",
                    "Aucune demande enregistrée."
                )
            );

            return;
        }

        // Placer la référence issue de la confirmation
        // en premier, puis afficher les autres demandes.
        demandes.sort((a, b) => {
            const premier =
                a.referenceSuivi === referenceCible ? -1 : 0;

            const second =
                b.referenceSuivi === referenceCible ? -1 : 0;

            return premier - second;
        });

        demandes.forEach(demande => {
            listeDemandes.appendChild(
                afficherCarte(demande)
            );
        });
    }

    // =============================================
    // DEMANDER LE CODE EMAIL
    // =============================================

    demandeCodeForm.addEventListener(
        "submit",
        async event => {

            event.preventDefault();

            const bouton =
                demandeCodeForm.querySelector(
                    'button[type="submit"]'
                );

            bouton.disabled = true;
            message.hidden = true;

            try {

                const resultat = await envoyer(
                    "/api/etudiant/suivi/demander-code",
                    informationsEtudiant()
                );

                sectionIdentification.hidden = true;
                sectionCode.hidden = false;

                afficherMessage(
                    "info",
                    resultat.message
                );

            } catch (error) {

                afficherMessage(
                    "danger",
                    "Impossible de demander le code. " +
                    error.message
                );

            } finally {
                bouton.disabled = false;
            }
        }
    );

    // =============================================
    // VERIFIER LE CODE EMAIL
    // =============================================

    verifierCodeForm.addEventListener(
        "submit",
        async event => {

            event.preventDefault();

            const bouton =
                verifierCodeForm.querySelector(
                    'button[type="submit"]'
                );

            bouton.disabled = true;

            try {

                await envoyer(
                    "/api/etudiant/suivi/verifier-code",
                    {
                        code:
                            document.getElementById("code")
                                .value.trim()
                    }
                );

                await chargerDemandes();

            } catch (error) {

                afficherMessage(
                    "danger",
                    "Code invalide ou expiré. " +
                    error.message
                );

            } finally {
                bouton.disabled = false;
            }
        }
    );

    // =============================================
    // ACTUALISER LES DEMANDES
    // =============================================

    document.getElementById("actualiserDemandes")
        .addEventListener("click", async () => {

            try {
                await chargerDemandes();
            } catch (error) {

                afficherMessage(
                    "danger",
                    "Impossible d'actualiser les demandes."
                );
            }
        });

    // Si une session vérifiée existe déjà,
    // afficher directement les demandes.
    // Sinon, présenter le formulaire d'identité.
    chargerDemandes().catch(() => {
        sectionIdentification.hidden = false;
        sectionCode.hidden = true;
        sectionResultat.hidden = true;
    });

});
