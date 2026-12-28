/* Graphiques des tableaux de bord (Chart.js 4). */
function afficherGraphiques(d) {
    const COULEUR = { attente: '#e6a23c', ok: '#2f9e6e', ko: '#d1495b', bleu: '#285dab' };

    Chart.defaults.font.family = 'inherit';
    Chart.defaults.color = '#5b6b7e';

    new Chart(document.getElementById('graphEtat'), {
        type: 'doughnut',
        data: {
            labels: ['En attente', 'Acceptées', 'Refusées'],
            datasets: [{
                data: [d.enAttente, d.acceptees, d.refusees],
                backgroundColor: [COULEUR.attente, COULEUR.ok, COULEUR.ko],
                borderWidth: 0
            }]
        },
        options: {
            maintainAspectRatio: false,
            cutout: '66%',
            plugins: { legend: { position: 'bottom' } }
        }
    });

    new Chart(document.getElementById('graphJours'), {
        type: 'line',
        data: {
            labels: d.joursLabels,
            datasets: [{
                label: 'Demandes',
                data: d.joursValeurs,
                borderColor: COULEUR.bleu,
                backgroundColor: 'rgba(40, 93, 171, 0.12)',
                fill: true,
                tension: 0.3,
                pointRadius: 3
            }]
        },
        options: {
            maintainAspectRatio: false,
            plugins: { legend: { display: false } },
            scales: { y: { beginAtZero: true, ticks: { precision: 0 } } }
        }
    });

    const graphGroupes = document.getElementById('graphGroupes');
    if (graphGroupes) {
        new Chart(graphGroupes, {
            type: 'bar',
            data: {
                labels: d.groupesLabels,
                datasets: [
                    { label: 'En attente', data: d.groupesEnAttente, backgroundColor: COULEUR.attente },
                    { label: 'Acceptées', data: d.groupesAcceptees, backgroundColor: COULEUR.ok },
                    { label: 'Refusées', data: d.groupesRefusees, backgroundColor: COULEUR.ko }
                ]
            },
            options: {
                maintainAspectRatio: false,
                plugins: { legend: { position: 'bottom' } },
                scales: {
                    x: { stacked: true, grid: { display: false } },
                    y: { stacked: true, beginAtZero: true, ticks: { precision: 0 } }
                }
            }
        });
    }

    // ---------- Réclamations ----------
    new Chart(document.getElementById('graphRecStatut'), {
        type: 'doughnut',
        data: {
            labels: ['En attente', 'En cours', 'Traitées'],
            datasets: [{
                data: [d.recEnAttente, d.recEnCours, d.recTraitees],
                backgroundColor: [COULEUR.attente, COULEUR.bleu, COULEUR.ok],
                borderWidth: 0
            }]
        },
        options: {
            maintainAspectRatio: false,
            cutout: '66%',
            plugins: { legend: { position: 'bottom' } }
        }
    });

    new Chart(document.getElementById('graphRecMotif'), {
        type: 'bar',
        data: {
            labels: ['Retard', 'Refus'],
            datasets: [{
                label: 'Réclamations',
                data: [d.recRetard, d.recRefus],
                backgroundColor: [COULEUR.attente, COULEUR.ko],
                borderRadius: 6,
                maxBarThickness: 60
            }]
        },
        options: {
            maintainAspectRatio: false,
            plugins: { legend: { display: false } },
            scales: {
                x: { grid: { display: false } },
                y: { beginAtZero: true, ticks: { precision: 0 } }
            }
        }
    });

    const graphRecGroupes = document.getElementById('graphRecGroupes');
    if (graphRecGroupes) {
        new Chart(graphRecGroupes, {
            type: 'bar',
            data: {
                labels: d.groupesLabels,
                datasets: [{
                    label: 'Réclamations',
                    data: d.groupesReclamations,
                    backgroundColor: '#6c5ce7',
                    borderRadius: 6,
                    maxBarThickness: 40
                }]
            },
            options: {
                indexAxis: 'y',
                maintainAspectRatio: false,
                plugins: { legend: { display: false } },
                scales: {
                    x: { beginAtZero: true, ticks: { precision: 0 } },
                    y: { grid: { display: false } }
                }
            }
        });
    }
}