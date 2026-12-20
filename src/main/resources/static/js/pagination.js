/*
 * Pagination des tableaux de l'espace administration.
 * S'applique automatiquement à chaque tableau de la page qui a plus de LIGNES_PAR_PAGE lignes
 * (demandes à traiter, historique, réclamations...). Aucune modification des pages n'est nécessaire.
 */
document.addEventListener('DOMContentLoaded', function () {
    var LIGNES_PAR_PAGE = 10;

    document.querySelectorAll('main table').forEach(function (table) {
        var corps = table.tBodies[0];
        if (!corps) return;

        var lignes = Array.prototype.slice.call(corps.rows);
        if (lignes.length <= LIGNES_PAR_PAGE) return;

        var nbPages = Math.ceil(lignes.length / LIGNES_PAR_PAGE);
        var pageCourante = 1;

        // La barre de pagination se place sous la carte qui contient le tableau.
        var bloc = table.closest('.card') || table.closest('.table-responsive') || table;
        var barre = document.createElement('div');
        barre.className = 'pagination-barre';
        bloc.insertAdjacentElement('afterend', barre);

        function numerosAffiches() {
            // 1 ... 4 5 6 ... 12
            var pages = [];
            for (var p = 1; p <= nbPages; p++) {
                if (p === 1 || p === nbPages || Math.abs(p - pageCourante) <= 1) {
                    pages.push(p);
                } else if (pages[pages.length - 1] !== '...') {
                    pages.push('...');
                }
            }
            return pages;
        }

        function bouton(libelle, page, actif, desactive) {
            var li = document.createElement('li');
            li.className = 'page-item' + (actif ? ' active' : '') + (desactive ? ' disabled' : '');
            var lien = document.createElement(desactive || page === null ? 'span' : 'a');
            lien.className = 'page-link';
            lien.innerHTML = libelle;
            if (!desactive && page !== null) {
                lien.href = '#';
                lien.addEventListener('click', function (e) {
                    e.preventDefault();
                    afficher(page);
                    bloc.scrollIntoView({ behavior: 'smooth', block: 'start' });
                });
            }
            li.appendChild(lien);
            return li;
        }

        function afficher(page) {
            pageCourante = page;
            var debut = (page - 1) * LIGNES_PAR_PAGE;
            var fin = debut + LIGNES_PAR_PAGE;
            lignes.forEach(function (ligne, i) {
                ligne.style.display = (i >= debut && i < fin) ? '' : 'none';
            });

            barre.innerHTML = '';

            var info = document.createElement('div');
            info.className = 'pagination-info';
            info.textContent = 'Lignes ' + (debut + 1) + ' à ' + Math.min(fin, lignes.length)
                + ' sur ' + lignes.length;
            barre.appendChild(info);

            var ul = document.createElement('ul');
            ul.className = 'pagination pagination-sm mb-0';
            ul.appendChild(bouton('&lsaquo;', page - 1, false, page === 1));
            numerosAffiches().forEach(function (p) {
                ul.appendChild(p === '...' ? bouton('&hellip;', null, false, true)
                                           : bouton(String(p), p, p === page, false));
            });
            ul.appendChild(bouton('&rsaquo;', page + 1, false, page === nbPages));

            var nav = document.createElement('nav');
            nav.setAttribute('aria-label', 'Pagination');
            nav.appendChild(ul);
            barre.appendChild(nav);
        }

        afficher(1);
    });
});