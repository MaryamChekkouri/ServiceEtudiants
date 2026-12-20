/*
 * Suivi par référence : on affiche seulement la demande de la référence saisie.
 * Aucune session : chaque recherche est indépendante.
 */
document.addEventListener("DOMContentLoaded", () => {

    const form = document.getElementById("rechercheForm");
    const champ = document.getElementById("reference");
    const bouton = form.querySelector('button[type="submit"]');
    const message = document.getElementById("messageSuivi");
    const section = document.getElementById("sectionResultat");
    const zone = document.getElementById("carteDemande");

    const ETATS = {
        EN_ATTENTE: { texte: "En attente", classe: "text-bg-warning" },
        ACCEPTEE: { texte: "Acceptée", classe: "text-bg-success" },
        REFUSEE: { texte: "Refusée", classe: "text-bg-danger" }
    };

    function entetes() {
        const h = { "Content-Type": "application/json" };
        const token = document.querySelector('meta[name="_csrf"]');
        const header = document.querySelector('meta[name="_csrf_header"]');
        if (token?.content && header?.content) {
            h[header.content] = token.content;
        }
        return h;
    }

    function afficherMessage(type, texte) {
        message.className = "alert mt-3 alert-" + type;
        message.textContent = texte;
        message.hidden = false;
    }

    function formaterDate(valeur) {
        if (!valeur) return "-";
        const d = new Date(valeur);
        return d.toLocaleDateString("fr-FR") + " "
            + d.toLocaleTimeString("fr-FR", { hour: "2-digit", minute: "2-digit" });
    }

    // Construit la carte de la demande sans innerHTML (pas d'injection possible).
    function carteDemande(d) {
        const etat = ETATS[d.etat] || { texte: d.etat, classe: "text-bg-secondary" };

        const carte = document.createElement("div");
        carte.className = "border border-primary rounded-3 p-3 bg-white";

        const haut = document.createElement("div");
        haut.className = "d-flex justify-content-between align-items-start gap-2 flex-wrap";

        const gauche = document.createElement("div");
        const titre = document.createElement("strong");
        titre.textContent = d.document;
        const ref = document.createElement("div");
        ref.className = "small text-secondary text-break";
        ref.textContent = d.reference;
        const nom = document.createElement("div");
        nom.className = "small";
        nom.textContent = "Étudiant : " + d.etudiant;
        gauche.append(titre, ref, nom);

        const badge = document.createElement("span");
        badge.className = "badge " + etat.classe;
        badge.textContent = etat.texte;

        haut.append(gauche, badge);

        const dates = document.createElement("div");
        dates.className = "small mt-2";
        dates.textContent = "Demandée le " + formaterDate(d.dateSoumission)
            + (d.dateDecision ? " · décision le " + formaterDate(d.dateDecision) : "");

        carte.append(haut, dates);

        if (d.motifRefus) {
            const motif = document.createElement("div");
            motif.className = "alert alert-danger small mt-2 mb-0 py-2";
            motif.textContent = "Motif du refus : " + d.motifRefus;
            carte.appendChild(motif);
        }

        return carte;
    }

    form.addEventListener("submit", async event => {
        event.preventDefault();

        message.hidden = true;
        section.hidden = true;
        zone.replaceChildren();

        const reference = champ.value.trim();
        if (!reference) {
            champ.reportValidity();
            return;
        }

        bouton.disabled = true;

        try {
            const response = await fetch("/api/etudiant/suivi/rechercher", {
                method: "POST",
                headers: entetes(),
                credentials: "same-origin",
                body: JSON.stringify({ reference: reference })
            });

            if (response.status === 404) {
                afficherMessage("warning", "Aucune demande ne correspond à cette référence.");
                return;
            }
            if (!response.ok) {
                throw new Error("HTTP " + response.status);
            }

            const demande = await response.json();

            zone.appendChild(carteDemande(demande));
            section.hidden = false;

        } catch (error) {
            afficherMessage("danger", "Recherche impossible pour le moment (" + error.message + ").");
        } finally {
            bouton.disabled = false;
        }
    });
});