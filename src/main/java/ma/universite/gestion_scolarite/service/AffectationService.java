package ma.universite.gestion_scolarite.service;

import java.util.List;

import ma.universite.gestion_scolarite.entity.Administrateur;
import ma.universite.gestion_scolarite.entity.Role;
import ma.universite.gestion_scolarite.entity.Service;
import ma.universite.gestion_scolarite.repository.AdministrateurRepository;
import ma.universite.gestion_scolarite.repository.ServiceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// L'annotation est ecrite en entier car notre entite s'appelle aussi "Service".
@org.springframework.stereotype.Service
public class AffectationService {

    private final ServiceRepository serviceRepository;
    private final AdministrateurRepository administrateurRepository;

    public AffectationService(ServiceRepository serviceRepository,
                              AdministrateurRepository administrateurRepository) {
        this.serviceRepository = serviceRepository;
        this.administrateurRepository = administrateurRepository;
    }

    public List<Service> listerServices() {
        return serviceRepository.findAllByOrderByNomAsc();
    }

    /** Gestionnaires que l'on peut affecter : role ADMIN_SERVICE et compte actif. */
    public List<Administrateur> listerGestionnairesActifs() {
        return administrateurRepository.findByRoleOrderByIdentifiantAsc(Role.ADMIN_SERVICE)
                .stream()
                .filter(Administrateur::isActif)
                .toList();
    }

    /**
     * Affecte un gestionnaire a un service. idAdmin = null retire l'affectation.
     * Leve IllegalStateException (message affichable) si une regle metier est violee.
     */
    @Transactional
    public void affecter(Long idService, Long idAdmin) {
        Service service = serviceRepository.findById(idService)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service introuvable"));

        if (idAdmin == null) {
            service.setAdmin(null);
            serviceRepository.save(service);
            return;
        }

        Administrateur admin = administrateurRepository.findById(idAdmin)
                .filter(a -> a.getRole() == Role.ADMIN_SERVICE)
                .orElseThrow(() -> new IllegalStateException("Gestionnaire introuvable"));

        if (!admin.isActif()) {
            throw new IllegalStateException("Ce compte est desactive : impossible de l'affecter");
        }

        serviceRepository.findByAdminId(idAdmin).ifPresent(autre -> {
            if (!autre.getId().equals(idService)) {
                throw new IllegalStateException(
                        "Ce gestionnaire est deja affecte au service " + autre.getNom()
                                + ". Retirez-le d'abord de ce service.");
            }
        });

        service.setAdmin(admin);
        serviceRepository.save(service);
    }
}