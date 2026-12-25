document.addEventListener('DOMContentLoaded', () => {
    const form = document.getElementById('rechercheForm');
    const reference = document.getElementById('reference');
    const resultat = document.getElementById('sectionResultat');
    const message = document.getElementById('messageSuivi');
    const bouton = document.getElementById('boutonRechercher');

    function afficher(type, texte) {
        message.hidden = false;
        message.className = 'alert mt-3 alert-' + type;
        message.textContent = texte;
    }
    function entetes() {
        const headers = {'Content-Type':'application/json'};
        const token = document.querySelector('meta[name="_csrf"]');
        const header = document.querySelector('meta[name="_csrf_header"]');
        if (token?.content && header?.content) headers[header.content] = token.content;
        return headers;
    }
    reference.addEventListener('input', () => { resultat.hidden = message.hidden = true; });
    const formatDate = v => v ? new Date(v).toLocaleString('fr-FR') : '—';
    form.addEventListener('submit', async event => {
        event.preventDefault();
        message.hidden = true;
        resultat.hidden = true;
        if (!form.reportValidity()) return;
        bouton.disabled = true;
        const data = {reference:reference.value.trim()};
        reference.readOnly = true;
        try {
            const response = await fetch('/api/etudiant/suivi/rechercher', {
                method:'POST', credentials:'same-origin', headers:entetes(), body:JSON.stringify(data)
            });
            if (!response.ok) {
                if (response.status === 400) throw new Error('Copiez la référence longue reçue par email. Pour une ancienne référence courte, contactez la scolarité.');
                if (response.status === 409) throw new Error('Cette demande n’est plus en attente. Consultez votre email de décision.');
                if (response.status === 404) throw new Error('Référence introuvable.');
                if (response.status === 403) throw new Error('Session expirée. Actualisez la page.');
                throw new Error('Recherche impossible (HTTP ' + response.status + ').');
            }
            const d = await response.json();
            document.getElementById('documentDemande').textContent = d.document;
            document.getElementById('referenceDemande').textContent = d.referenceSuivi;
            document.getElementById('etatDemande').textContent = 'En attente';
            document.getElementById('dateDemande').textContent = formatDate(d.dateSoumission);
            resultat.hidden = false;
            afficher('success','Demande trouvée. Vous pouvez saisir une autre référence dans la même session.');
        } catch (err) {
            afficher('danger',err.message);
        } finally { reference.readOnly = false; bouton.disabled = false; }
    });
});
