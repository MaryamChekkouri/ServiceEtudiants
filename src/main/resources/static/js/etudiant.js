document.addEventListener("DOMContentLoaded", function () {

    // ==================================================
    // Champs propres à chaque type de document
    // ==================================================
    const formulaires = {

        SCOLARITE: `
            <label class="form-label" for="annee">Année universitaire</label>
            <input class="form-control" id="annee" name="annee" placeholder="2026-2027" required>
        `,

        REUSSITE: `
            <div class="row g-3">
                <div class="col-md-6">
                    <label class="form-label" for="formation">Formation</label>
                    <input class="form-control" id="formation" name="formation" required>
                </div>
                <div class="col-md-6">
                    <label class="form-label" for="anneeReussite">Année de réussite</label>
                    <input class="form-control" id="anneeReussite" name="anneeReussite" placeholder="2025-2026" required>
                </div>
            </div>
        `,

        RELEVE: `
            <label class="form-label" for="semestre">Semestre concerné</label>
            <select id="semestre" name="semestre" class="form-select" required>
                <option value="">Choisir un semestre</option>
                <option>S1</option><option>S2</option><option>S3</option>
                <option>S4</option><option>S5</option><option>S6</option>
            </select>
        `,

        STAGE: `
            <div class="row g-3">
                <div class="col-md-6">
                    <label class="form-label" for="entreprise">Entreprise d'accueil</label>
                    <input class="form-control" id="entreprise" name="entreprise" required>
                </div>
                <div class="col-md-6">
                    <label class="form-label" for="encadrant">Encadrant</label>
                    <input class="form-control" id="encadrant" name="encadrant" required>
                </div>
                <div class="col-12">
                    <label class="form-label" for="sujet">Sujet du stage</label>
                    <input class="form-control" id="sujet" name="sujet" required>
                </div>
                <div class="col-md-6">
                    <label class="form-label" for="dateDebut">Date de début</label>
                    <input type="date" class="form-control" id="dateDebut" name="dateDebut" required>
                </div>
                <div class="col-md-6">
                    <label class="form-label" for="dateFin">Date de fin</label>
                    <input type="date" class="form-control" id="dateFin" name="dateFin" required>
                </div>
                <div class="col-12">
                    <label class="form-label" for="pieceJointe">Pièce jointe justificative</label>
                    <input type="file" class="form-control" id="pieceJointe" name="pieceJointe"
                           accept=".pdf,.jpg,.jpeg,.png" required>
                    <div class="form-text">Formats autorisés : PDF, JPG, PNG. Taille maximale : 5 Mo.</div>
                </div>
            </div>
        `
    };

    const TYPES_DOCUMENTS = { SCOLARITE: 1, REUSSITE: 2, RELEVE: 3, STAGE: 4 };

    // Noms des champs propres aux documents (le reste du formulaire n'est pas envoyé dans "informations").
    const CHAMPS_SPECIFIQUES = [
        "annee", "formation", "anneeReussite", "semestre",
        "entreprise", "encadrant", "sujet", "dateDebut", "dateFin"
    ];

    const form = document.getElementById("demandeForm");
    const select = document.getElementById("typeDocument");
    const zoneChamps = document.getElementById("champsSpecifiques");
    const bouton = document.getElementById("soumettreDemande");
    const resultat = document.getElementById("resultatEnvoi");
    const etatIdentite = document.getElementById("etatIdentite");

    const email = document.getElementById("email");
    const apogee = document.getElementById("apogee");
    const cin = document.getElementById("cin");

    // ==================================================
    // Utilitaires
    // ==================================================
    function entetes(json) {
        const h = {};
        const token = document.querySelector('meta[name="_csrf"]');
        const header = document.querySelector('meta[name="_csrf_header"]');
        if (token?.content && header?.content) {
            h[header.content] = token.content;
        }
        if (json) {
            h["Content-Type"] = "application/json";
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
    // (dès que les trois champs sont remplis)
    // ==================================================
    let identiteVerifiee = false;
    let derniereIdentite = "";

    function marquerIdentite(etat) {
        [email, apogee, cin].forEach(champ => {
            champ.classList.toggle("is-valid", etat === "ok");
            champ.classList.toggle("is-invalid", etat === "ko");
        });

        if (etat === "ok") {
            etatIdentite.className = "small fw-normal text-success";
            etatIdentite.textContent = "✓ Informations vérifiées";
        } else if (etat === "ko") {
            etatIdentite.className = "small fw-normal text-danger";
            etatIdentite.textContent = "Informations incorrectes";
        } else if (etat === "encours") {
            etatIdentite.className = "small fw-normal text-secondary";
            etatIdentite.textContent = "Vérification…";
        } else {
            etatIdentite.textContent = "";
        }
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
                headers: entetes(true),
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
    // Choix du document : affiche les champs adaptés
    // ==================================================
    select.addEventListener("change", () => {
        zoneChamps.innerHTML = formulaires[select.value] || "";
    });

    // ==================================================
    // Contrôles avant envoi
    // ==================================================
    function controlerFormulaire() {

        if (!form.checkValidity()) {
            form.reportValidity();
            return false;
        }

        const debut = form.elements.namedItem("dateDebut");
        const fin = form.elements.namedItem("dateFin");

        if (debut && fin && fin.value < debut.value) {
            fin.setCustomValidity("La fin du stage doit être après le début.");
            fin.reportValidity();
            fin.addEventListener("change", () => fin.setCustomValidity(""), { once: true });
            return false;
        }

        if (select.value === "STAGE") {
            const champ = form.elements.namedItem("pieceJointe");
            const fichier = champ?.files?.[0];

            if (!fichier) {
                champ?.reportValidity();
                return false;
            }
            if (fichier.size > 5 * 1024 * 1024) {
                afficherMessage("danger", "Le fichier ne doit pas dépasser 5 Mo.");
                return false;
            }
            if (!/\.(pdf|jpg|jpeg|png)$/i.test(fichier.name)) {
                afficherMessage("danger", "Choisissez un fichier PDF, JPG ou PNG.");
                return false;
            }
        }

        return true;
    }

    // ==================================================
    // Envoi de la demande
    // ==================================================
    form.addEventListener("submit", async event => {

        event.preventDefault();
        resultat.hidden = true;

        if (!controlerFormulaire()) {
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

        const informations = {};
        CHAMPS_SPECIFIQUES.forEach(nom => {
            const champ = form.elements.namedItem(nom);
            if (champ) {
                informations[nom] = champ.value.trim();
            }
        });

        const demande = Object.assign(identite(), {
            idTypeDocument: TYPES_DOCUMENTS[select.value],
            informations: informations
        });

        let body;
        let headers;

        if (select.value === "STAGE") {
            // Convention de stage : envoi multipart avec le fichier.
            const fichier = form.elements.namedItem("pieceJointe").files[0];
            body = new FormData();
            body.append("demande", new Blob([JSON.stringify(demande)], { type: "application/json" }));
            body.append("pieceJointe", fichier, fichier.name);
            headers = entetes(false);
        } else {
            body = JSON.stringify(demande);
            headers = entetes(true);
        }

        bouton.textContent = "Envoi…";

        try {
            const response = await fetch("/api/etudiant/demandes", {
                method: "POST",
                headers: headers,
                credentials: "same-origin",
                body: body
            });

            if (!response.ok) {
                // Le serveur explique le refus (par exemple une demande identique déjà en cours).
                let texte = "Impossible d'enregistrer la demande (HTTP " + response.status + ").";
                try {
                    const erreur = await response.json();
                    if (erreur.message) texte = erreur.message;
                } catch (e) { /* réponse sans JSON */ }
                throw new Error(texte);
            }

            const data = await response.json();

            const confirmation = {
                referenceSuivi: data.referenceSuivi,
                etat: data.etat,
                document: select.options[select.selectedIndex].text.trim()
            };

            try {
                sessionStorage.setItem("confirmationDemande", JSON.stringify(confirmation));
                window.location.assign("/confirmation");
                return;
            } catch (storageError) {
                // La demande est enregistrée : on affiche la référence ici.
            }

            afficherMessage("success",
                "Demande enregistrée. Référence : " + data.referenceSuivi
                + ". Elle vous a aussi été envoyée par e-mail.");
            bouton.textContent = "Demande envoyée";

        } catch (error) {
            afficherMessage("danger", error.message === "Failed to fetch"
                ? "Connexion au serveur impossible. Réessayez dans un instant."
                : error.message);
            bouton.textContent = "Envoyer la demande";
            bouton.disabled = false;
        }
    });
});