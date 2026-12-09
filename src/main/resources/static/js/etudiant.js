
document.addEventListener("DOMContentLoaded", function () {

    const etapes = [1, 2, 3, 4].map(n =>
        document.getElementById(`etape${n}`)
    );

    const label = document.getElementById("etape-label");

    function afficherEtape(numero) {
        etapes.forEach((element, index) => {
            element.hidden = (index !== numero - 1);
        });

        label.textContent = `Étape ${numero} / 4`;
    }

    // Les champs selon le document sélectionné
    const formulaires = {
        SCOLARITE: `
            <label class="form-label">Année universitaire</label>
            <input class="form-control" name="annee"
                   placeholder="2026-2027" required>
        `,

        REUSSITE: `
            <label class="form-label">Formation</label>
            <input class="form-control mb-3"
                   name="formation" required>

            <label class="form-label">Année de réussite</label>
            <input class="form-control"
                   name="anneeReussite"
                   placeholder="2025-2026" required>
        `,

        RELEVE: `
            <label class="form-label">Semestre concerné</label>
            <select name="semestre" class="form-select" required>
                <option value="">Choisir un semestre</option>
                <option>S1</option>
                <option>S2</option>
                <option>S3</option>
                <option>S4</option>
                <option>S5</option>
                <option>S6</option>
            </select>
        `,

        STAGE: `
            <label class="form-label">Entreprise d'accueil</label>
            <input class="form-control mb-3"
                   name="entreprise" required>

            <label class="form-label">Encadrant</label>
            <input class="form-control mb-3"
                   name="encadrant" required>

            <label class="form-label">Sujet du stage</label>
            <input class="form-control mb-3" name="sujet" required>

            <label class="form-label">Date de début</label>
            <input type="date" class="form-control mb-3"
                   name="dateDebut" required>

            <label class="form-label">Date de fin</label>
            <input type="date" class="form-control"
                   name="dateFin" required>
        `
    };

    const identificationForm =
        document.getElementById("identificationForm");

    const documentForm =
        document.getElementById("documentForm");

    const detailsForm =
        document.getElementById("detailsForm");

    // Étape 1 : identification
    identificationForm.addEventListener("submit", event => {
        event.preventDefault();
        afficherEtape(2);
    });

    // Étape 2 : choix du document
    documentForm.addEventListener("submit", event => {
        event.preventDefault();

        const select = document.getElementById("typeDocument");

        if (!select.value) {
            select.reportValidity();
            return;
        }

        document.getElementById("documentChoisi")
            .textContent =
            select.options[select.selectedIndex].text;

        document.getElementById("champsSpecifiques")
            .innerHTML = formulaires[select.value];

        afficherEtape(3);
    });

    // Étape 3 : informations complémentaires
    detailsForm.addEventListener("submit", event => {
        event.preventDefault();

        const debut = detailsForm.elements.namedItem("dateDebut");
        const fin = detailsForm.elements.namedItem("dateFin");

        if (debut && fin && fin.value < debut.value) {
            fin.setCustomValidity(
                "La fin du stage doit être après le début."
            );
            fin.reportValidity();
            fin.addEventListener("change", () => {
                fin.setCustomValidity("");
            }, { once: true });
            return;
        }

        afficherResume();
        afficherEtape(4);
    });

    function afficherResume() {
        const select = document.getElementById("typeDocument");
        const resume = document.getElementById("resumeDemande");

        resume.replaceChildren();

        function ajouterLigne(titre, valeur) {
            const ligne = document.createElement("p");
            const libelle = document.createElement("strong");

            libelle.textContent = `${titre} : `;
            ligne.appendChild(libelle);
            ligne.appendChild(document.createTextNode(valeur));
            resume.appendChild(ligne);
        }

        ajouterLigne("Email",
            document.getElementById("email").value);

        ajouterLigne("Apogée",
            document.getElementById("apogee").value);

        const cin = document.getElementById("cin").value;
        ajouterLigne("CIN", "••••" + cin.slice(-2));

        ajouterLigne("Document",
            select.options[select.selectedIndex].text);

        const noms = {
            annee: "Année universitaire",
            formation: "Formation",
            anneeReussite: "Année de réussite",
            semestre: "Semestre",
            entreprise: "Entreprise",
            encadrant: "Encadrant",
            sujet: "Sujet du stage",
            dateDebut: "Début du stage",
            dateFin: "Fin du stage"
        };

        const donnees = new FormData(detailsForm);

        for (const [nom, valeur] of donnees.entries()) {
            ajouterLigne(noms[nom] || nom, String(valeur));
        }
    }

    const boutonSoumettre =
        document.getElementById("soumettreDemande");

    boutonSoumettre.addEventListener("click", async function () {

        const resultat = document.getElementById("resultatEnvoi");

        resultat.hidden = true;

        const typesDocuments = {
            SCOLARITE: 1,
            REUSSITE: 2,
            RELEVE: 3,
            STAGE: 4
        };

        const typeSelectionne =
            document.getElementById("typeDocument").value;

        const informations = Object.fromEntries(
            new FormData(detailsForm).entries()
        );

        const demande = {
            email: document.getElementById("email").value.trim(),
            numeroApogee:
                document.getElementById("apogee").value.trim(),
            cin: document.getElementById("cin").value.trim(),
            idTypeDocument: typesDocuments[typeSelectionne],
            informations: informations
        };

        const headers = {
            "Content-Type": "application/json"
        };

        const csrfToken =
            document.querySelector('meta[name="_csrf"]');

        const csrfHeader =
            document.querySelector('meta[name="_csrf_header"]');

        if (csrfToken && csrfHeader &&
            csrfToken.content && csrfHeader.content) {

            headers[csrfHeader.content] = csrfToken.content;
        }

        boutonSoumettre.disabled = true;

        try {
            const response = await fetch(
                "/api/etudiant/demandes",
                {
                    method: "POST",
                    headers: headers,
                    credentials: "same-origin",
                    body: JSON.stringify(demande)
                }
            );

            if (!response.ok) {
                throw new Error(
                    `Échec de la demande (HTTP ${response.status})`
                );
            }

            const data = await response.json();

            const select = document.getElementById("typeDocument");

            const confirmation = {
                referenceSuivi: data.referenceSuivi,
                etat: data.etat,
                document: select.options[select.selectedIndex].text.trim()
            };

            try {
                sessionStorage.setItem(
                    "confirmationDemande",
                    JSON.stringify(confirmation)
                );

                window.location.assign("/confirmation");
                return;

            } catch (error) {
                // La demande est déjà enregistrée.
                // Si le stockage local est bloqué, afficher
                // la référence sans relancer la soumission.
                resultat.className = "alert alert-success mt-3";
                resultat.textContent =
                    "Demande enregistrée ! Référence : " +
                    data.referenceSuivi;

                resultat.hidden = false;
                boutonSoumettre.textContent = "Demande envoyée";
            }

            resultat.className = "alert alert-success mt-3";
            resultat.textContent =
                `Demande enregistrée ! Référence : ${data.referenceSuivi}. ` +
                `Statut : ${data.etat}`;

            resultat.hidden = false;

            boutonSoumettre.textContent = "Demande envoyée";

        } catch (error) {

            resultat.className = "alert alert-danger mt-3";

            resultat.textContent =
                "Impossible d'enregistrer la demande. " +
                "Vérifiez vos informations ou la connexion au serveur. " +
                error.message;

            resultat.hidden = false;
            boutonSoumettre.disabled = false;
        }
    });

    document.getElementById("retour1")
        .addEventListener("click", () => afficherEtape(1));

    document.getElementById("retour2")
        .addEventListener("click", () => afficherEtape(2));

    document.getElementById("retour3")
        .addEventListener("click", () => afficherEtape(3));

    afficherEtape(1);
});
