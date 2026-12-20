package ma.universite.gestion_scolarite.service;

import java.util.List;

import ma.universite.gestion_scolarite.dto.GestionnaireForm;
import ma.universite.gestion_scolarite.entity.Administrateur;
import ma.universite.gestion_scolarite.entity.Role;
import ma.universite.gestion_scolarite.repository.AdministrateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GestionnaireService {

    private final AdministrateurRepository repository;
    private final PasswordEncoder passwordEncoder;

    public GestionnaireService(AdministrateurRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<Administrateur> lister() {
        return repository.findByRoleOrderByIdentifiantAsc(Role.ADMIN_SERVICE);
    }

    public Administrateur trouver(Long id) {
        return repository.findById(id)
                .filter(a -> a.getRole() == Role.ADMIN_SERVICE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Gestionnaire introuvable"));
    }

    /** idExclu = id du compte en cours de modification (null pour une creation). */
    public boolean identifiantExiste(String identifiant, Long idExclu) {
        return repository.findByIdentifiant(identifiant)
                .map(a -> idExclu == null || !a.getId().equals(idExclu))
                .orElse(false);
    }

    @Transactional
    public void creer(GestionnaireForm form) {
        Administrateur admin = new Administrateur(
                form.getIdentifiant().trim(),
                passwordEncoder.encode(form.getMotDePasse()),
                Role.ADMIN_SERVICE,
                true);
        repository.save(admin);
    }

    @Transactional
    public void modifier(Long id, GestionnaireForm form) {
        Administrateur admin = trouver(id);
        admin.setIdentifiant(form.getIdentifiant().trim());
        if (form.getMotDePasse() != null && !form.getMotDePasse().isBlank()) {
            admin.setMotDePasseHash(passwordEncoder.encode(form.getMotDePasse()));
        }
        repository.save(admin);
    }

    /** Active un compte desactive, desactive un compte actif. Retourne le nouvel etat. */
    @Transactional
    public boolean changerStatut(Long id) {
        Administrateur admin = trouver(id);
        admin.setActif(!admin.isActif());
        repository.save(admin);
        return admin.isActif();
    }
}