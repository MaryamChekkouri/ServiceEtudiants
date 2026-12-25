/*
 * Réclamation : formulaire autonome, mêmes champs d'identité que la demande,
 * puis un bloc par demande concernée (référence, motif automatique, message).
 * Aucune session.
 */
document.addEventListener("DOMContentLoaded", () => {

    const MAX_BLOCS = 5;

    const form = document.getElementById("reclamationForm");
    const bouton = document.getElementById("envoyerReclamation");
    const resultat = document.getElementById("resultatReclamation");
    const etatIdentite = document.getElementById("etatIdentite");
    const listeBlocs = document.getElementById("listeBlocs");
    const boutonAjouter = document.getElementById("ajouterBloc");

    const email = document.getElementById("email");
    const apogee = document.getElementById("apogee");
    const cin = document.getElementById("cin");

    // ==================================================
    // Utilitaires
    // ==================================================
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
        resultat.className = "alert mt-3 alert-" + type;
        resultat.textContent = texte;
        resultat.hidden = false;
    }

    function identite() {
        return {
            email: email.value.trim(),
            numeroApogee: apogee.value.trim(),
            cin: cin.value.trim()
        };
    }

    // ==================================================
    // Vérification automatique de l'identité
    // ==================================================
    let identiteVerifiee = false;
    let derniereIdentite = "";

    function marquerIdentite(etat) {
        [email, apogee, cin].forEach(champ => {
            champ.classList.toggle("is-valid", etat === "ok");
            champ.classList.toggle("is-invalid", etat === "ko");
        });

        const textes = {
            ok: ["text-success", "✓ Informations vérifiées"],
            ko: ["text-danger", "Informations incorrectes"],
            encours: ["text-secondary", "Vérification…"]
        };
        const t = textes[etat];
        etatIdentite.className = "small fw-normal " + (t ? t[0] : "");
        etatIdentite.textContent = t ? t[1] : "";
    }

    async function verifierIdentite() {
        const donnees = identite();

        if (!donnees.email || !donnees.numeroApogee || !donnees.cin || !email.checkValidity()) {
            identiteVerifiee = false;
            derniereIdentite = "";
            marquerIdentite(null);
            return false;
        }

        const cle = JSON.stringify(donnees);
        if (cle === derniereIdentite) {
            return identiteVerifiee;
        }
        derniereIdentite = cle;
        marquerIdentite("encours");

        try {
            const response = await fetch("/api/etudiant/identite/verifier", {
                method: "POST",
                headers: entetes(),
                credentials: "same-origin",
                body: cle
            });
            identiteVerifiee = response.ok;
        } catch (e) {
            identiteVerifiee = false;
        }

        marquerIdentite(identiteVerifiee ? "ok" : "ko");
        return identiteVerifiee;
    }

    [email, apogee, cin].forEach(champ => {
        champ.addEventListener("blur", verifierIdentite);
        champ.addEventListener("input", () => {
            identiteVerifiee = false;
            derniereIdentite = "";
            marquerIdentite(null);
        });
    });

    // ==================================================
    // Blocs de demande (1 à 5)
    // ==================================================
    const ETATS = {
        EN_ATTENTE: { texte: "En attente", classe: "text-bg-warning", motif: "Retard de traitement" },
        REFUSEE: { texte: "Refusée", classe: "text-bg-danger", motif: "Contestation du refus" },
        ACCEPTEE: { texte: "Acceptée", classe: "text-bg-success", motif: null }
    };

    function creerElement(tag, classe, texte) {
        const el = document.createElement(tag);
        if (classe) el.className = classe;
        if (texte !== undefined) el.textContent = texte;
        return el;
    }

    function renumeroter() {
        [...listeBlocs.children].forEach((bloc, i) => {
            bloc.querySelector(".titre-bloc").textContent = "Demande " + (i + 1);
        });
        boutonAjouter.hidden = listeBlocs.children.length >= MAX_BLOCS;
    }

    // Affiche le document, l'état et le motif déduit dès que la référence est saisie.
    function verifierDoublons() {
        const vues = new Map();
        let ok = true;
        listeBlocs.querySelectorAll(".champ-reference").forEach((champ, i) => {
            const cle = champ.value.trim().toUpperCase();
            const erreur = champ.nextElementSibling;
            const message = cle && vues.has(cle)
                ? "Référence déjà utilisée dans la demande " + vues.get(cle) + ". Choisissez une autre demande." : "";
            champ.setCustomValidity(message);
            erreur.textContent = message;
            erreur.hidden = !message;
            if (message) ok = false;
            else if (cle) vues.set(cle, i + 1);
        });
        return ok;
    }
        function actualiserReferences() {

            if (
                !email.value.trim() ||
                !apogee.value.trim() ||
                !cin.value.trim()
            ) {
                return;
            }

            document.querySelectorAll(".bloc-demande")
                .forEach(bloc => {

                    const reference = bloc.querySelector(
                        ".champ-reference"
                    );

                    if (reference && reference.value.trim()) {
                        analyserReference(bloc);
                    }
                });
        }

// Lorsque l'étudiant termine ses informations,
// vérifier automatiquement les références déjà saisies.
        [email, apogee, cin].forEach(champ => {

            champ.addEventListener("change", actualiserReferences);

        });
    async function analyserReference(bloc) {
        delete bloc.dataset.etat;
        const input = bloc.querySelector(".champ-reference");
        const info = bloc.querySelector(".info-demande");
        const reference = input.value.trim().toUpperCase();

        bloc.dataset.valide = "";
        info.replaceChildren();
        input.classList.remove("is-valid", "is-invalid");
        const champPreuve = bloc.querySelector(".champ-preuve");

        if (!reference) {
            return;
        }

        if (
            !email.value.trim() ||
            !apogee.value.trim() ||
            !cin.value.trim()
        ) {

            info.appendChild(
                creerElement(
                    "span",
                    "small text-secondary",
                    "Renseignez votre email, Apogée et CIN " +
                    "avant de vérifier la référence."
                )
            );

            return;
        }

        info.appendChild(creerElement("span", "small text-secondary", "Recherche de la demande…"));

        try {
            const response = await fetch("/api/etudiant/suivi/rechercher", {
                method: "POST",
                headers: entetes(),
                credentials: "same-origin",
                body: JSON.stringify({
                    reference: reference,
                    ...identite()
                })
            });
            if (input.value.trim().toUpperCase() !== reference) {
                return;
            }
            info.replaceChildren();


            if (!response.ok) {
                input.classList.add("is-invalid");

                let message;

                switch (response.status) {
                    case 400:
                        message = "Erreur de validation des informations.";
                        break;
                    case 401:
                    case 403:
                        message = "Accès refusé. Vérifiez votre session ou la sécurité.";
                        break;
                    case 404:
                        message = "Référence introuvable ou non associée à cet étudiant.";
                        break;
                    default:
                        message = "Erreur du serveur (HTTP " + response.status + ").";
                }

                info.replaceChildren(
                    creerElement("span", "small text-danger", message)
                );

                console.error("Recherche de demande : HTTP", response.status);
                return;
            }


            const d = await response.json();
            bloc.dataset.etat = d.etat;
            if (input.value.trim().toUpperCase() !== reference) {
                return;
            }
            const etat = ETATS[d.etat] || { texte: d.etat, classe: "text-bg-secondary", motif: null };

            info.append(
                creerElement("strong", "small me-2", d.document),
                creerElement("span", "badge " + etat.classe + " me-2", etat.texte)
            );

            if (etat.motif) {
                input.classList.add("is-valid");
                info.appendChild(creerElement("span", "small", "Motif : " + etat.motif));
                bloc.dataset.valide = "oui";


            } else {
                input.classList.add("is-invalid");
                info.appendChild(creerElement("span", "small text-danger",
                    "Demande acceptée : pas de réclamation possible."));
            }

        } catch (e) {
            info.replaceChildren(creerElement("span", "small text-danger", "Vérification impossible pour le moment."));
        }
    }

    function ajouterBloc() {
        if (listeBlocs.children.length >= MAX_BLOCS) {
            return null;
        }

        const bloc = creerElement("div", "border rounded-3 p-3 mb-3 bg-white bloc-demande");

        // En-tête : titre + bouton retirer
        const entete = creerElement("div", "d-flex justify-content-between align-items-center mb-2");
        entete.appendChild(creerElement("span", "fw-semibold titre-bloc"));
        if (listeBlocs.children.length > 0) {
            const retirer = creerElement("button", "btn btn-sm btn-outline-secondary", "Retirer");
            retirer.type = "button";
            retirer.addEventListener("click", () => {
                bloc.remove();
                verifierDoublons();
                renumeroter();
            });
            entete.appendChild(retirer);
        }

        // Référence
        const ref = creerElement("input", "form-control champ-reference");
        ref.type = "text";
        ref.maxLength = 60;
        ref.required = true;
        ref.autocomplete = "off";
        ref.spellcheck = false;
        ref.placeholder = "Référence : REF-XXXXXXXX-XXXX-XXXX-XXXX-XXXXXXXXXXXX";
        ref.setAttribute("aria-label", "Référence de la demande");


        let timerReference;

        ref.addEventListener("input", () => {
            verifierDoublons();

            clearTimeout(timerReference);

            bloc.dataset.valide = "";

            ref.classList.remove("is-valid", "is-invalid");

            bloc.querySelector(".info-demande").replaceChildren();

            const champPreuve = bloc.querySelector(".champ-preuve");

            champPreuve.value = "";

            if (ref.value.trim().length >= 8) {
                timerReference = setTimeout(() => {
                    analyserReference(bloc);
                }, 600);
            }
        });

        ref.addEventListener("blur", () => {

            clearTimeout(timerReference);

            if (ref.value.trim()) {
                analyserReference(bloc);
            }
        });

        const info = creerElement("div", "info-demande d-flex flex-wrap align-items-center mt-2");
        info.setAttribute("aria-live", "polite");

        // Message propre à cette demande
        const message = creerElement("textarea", "form-control mt-3 champ-message");
        message.rows = 3;
        message.minLength = 10;
        message.maxLength = 2000;
        message.required = true;
        message.placeholder = "Votre message pour cette demande (10 caractères minimum)";
        message.setAttribute("aria-label", "Message pour cette demande");




        const zonePreuve = creerElement("div", "zone-preuve mt-3");

        zonePreuve.hidden = false;

        const labelPreuve = creerElement(
            "label",
            "form-label small fw-semibold",
            "Pièce jointe (facultatif)"
        );

        const preuve = creerElement(
            "input",
            "form-control champ-preuve"
        );

        preuve.type = "file";
        preuve.accept = ".pdf,.jpg,.jpeg,.png";
        preuve.disabled = false;

        preuve.id = "preuve-" + Date.now()
            + "-" + listeBlocs.children.length;

        labelPreuve.htmlFor = preuve.id;

        const aide = creerElement(
            "div",
            "form-text",
            "PDF, JPG ou PNG — 5 Mo maximum."
        );

        zonePreuve.append(labelPreuve, preuve, aide);

        const erreur = creerElement("div", "small text-danger mt-1");
        erreur.setAttribute("role", "alert");
        erreur.hidden = true;
        bloc.append(entete, ref, erreur, info, message, zonePreuve);
        listeBlocs.appendChild(bloc);
        renumeroter();
        return ref;
    }

    boutonAjouter.addEventListener("click", () => ajouterBloc()?.focus());
    ajouterBloc();

    let referencePreRemplie = "";

    try {
        referencePreRemplie = sessionStorage.getItem(
            "referenceReclamation"
        ) || "";

        sessionStorage.removeItem(
            "referenceReclamation"
        );
    } catch (e) {
        // Saisie manuelle possible.
    }

    if (referencePreRemplie) {

        const premierChamp = listeBlocs.querySelector(
            ".champ-reference"
        );

        if (premierChamp) {
            premierChamp.value = referencePreRemplie;
        }
    }

    // ==================================================
    // Envoi
    // ==================================================
    form.addEventListener("submit", async event => {
        event.preventDefault();
        resultat.hidden = true;

        if (!verifierDoublons() || !form.checkValidity()) {
            form.reportValidity();
            return;
        }

        bouton.disabled = true;

        if (!(await verifierIdentite())) {
            afficherMessage("danger",
                "Informations étudiantes incorrectes. Vérifiez votre e-mail, Apogée et CIN.");
            email.focus();
            bouton.disabled = false;
            return;
        }

        const blocs = [...listeBlocs.querySelectorAll(".bloc-demande")];

        // Chaque référence doit avoir été reconnue (et ne pas être une demande acceptée).
        for (const bloc of blocs) {
            if (bloc.dataset.valide !== "oui") {
                await analyserReference(bloc);
            }
            if (bloc.dataset.valide !== "oui") {
                afficherMessage("danger", "Vérifiez la référence de la "
                    + bloc.querySelector(".titre-bloc").textContent.toLowerCase() + ".");
                bloc.querySelector(".champ-reference").focus();
                bouton.disabled = false;
                return;
            }
        }

        if (!verifierDoublons() || blocs.length !== listeBlocs.children.length || blocs.some(b => !b.isConnected)) {
            bouton.disabled = false;
            form.reportValidity();
            return;
        }
        const corps = Object.assign(identite(), {
            demandes: blocs.map(bloc => ({
                reference: bloc.querySelector(".champ-reference").value.trim(),
                message: bloc.querySelector(".champ-message").value.trim()
            }))
        });

        // Envoi multipart : le JSON + une preuve éventuelle par bloc (preuve0, preuve1...).
        const envoi = new FormData();
        envoi.append("reclamation", new Blob([JSON.stringify(corps)], { type: "application/json" }));

        for (let i = 0; i < blocs.length; i++) {

            const fichier = blocs[i]
                .querySelector(".champ-preuve")
                .files[0];

            if (!fichier) {
                continue;
            }

            if (
                fichier.size > 5 * 1024 * 1024 ||
                !/\.(pdf|jpe?g|png)$/i.test(fichier.name)
            ) {
                afficherMessage(
                    "danger",
                    "Pièce jointe invalide : PDF, JPG ou PNG, "
                    + "5 Mo maximum."
                );

                bouton.disabled = false;
                return;
            }

            envoi.append(
                "preuve" + i,
                fichier,
                fichier.name
            );
        }

        // Pas de Content-Type : le navigateur l'ajoute avec la bonne frontière multipart.
        const headers = entetes();
        delete headers["Content-Type"];

        try {
            const response = await fetch("/api/etudiant/reclamations", {
                method: "POST",
                headers: headers,
                credentials: "same-origin",
                body: envoi
            });

            if (!response.ok) {
                let texte = "Envoi impossible (HTTP " + response.status + ").";
                try {
                    const erreur = await response.json();
                    if (erreur.message) texte = erreur.message;
                } catch (e) { /* réponse sans JSON */ }
                throw new Error(texte);
            }

            afficherConfirmation(await response.json());

        } catch (error) {
            afficherMessage("danger", error.message);
            bouton.disabled = false;
        }
    });

    function afficherConfirmation(reclamations) {
        const liste = document.getElementById("listeCreees");
        liste.replaceChildren();

        reclamations.forEach(r => {
            const li = document.createElement("li");
            li.className = "list-group-item";

            const titre = document.createElement("strong");
            titre.textContent = r.document;

            const ref = document.createElement("div");
            ref.className = "small text-secondary text-break";
            ref.textContent = r.referenceDemande + " · "
                + (r.motif === "REFUS" ? "contestation du refus" : "retard de traitement");

            li.append(titre, ref);
            liste.appendChild(li);
        });

        form.hidden = true;
        document.getElementById("confirmationReclamation").hidden = false;
    }
});
