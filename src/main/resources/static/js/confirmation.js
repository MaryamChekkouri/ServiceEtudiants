document.addEventListener('DOMContentLoaded', () => {
    const brut = sessionStorage.getItem('confirmationDemande');
    if (!brut) { document.getElementById('aucuneConfirmation').hidden = false; return; }
    let demande;
    try { demande = JSON.parse(brut); } catch (_) { document.getElementById('aucuneConfirmation').hidden = false; return; }
    if (!demande?.referenceSuivi) { document.getElementById('aucuneConfirmation').hidden = false; return; }
    sessionStorage.removeItem('confirmationDemande');
    document.getElementById('documentDemande').textContent = demande.document || 'Document administratif';
    document.getElementById('statutDemande').textContent = (demande.etat || 'EN_ATTENTE').replaceAll('_',' ');
    // La référence n'est pas affichée à l'écran : elle est envoyée par email.
    document.getElementById('confirmation').hidden = false;
});
