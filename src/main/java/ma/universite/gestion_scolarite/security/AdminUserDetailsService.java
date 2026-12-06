package ma.universite.gestion_scolarite.security;

import java.util.ArrayList;
import java.util.List;

import ma.universite.gestion_scolarite.entity.Administrateur;
import ma.universite.gestion_scolarite.entity.Role;
import ma.universite.gestion_scolarite.repository.AdministrateurRepository;
import ma.universite.gestion_scolarite.repository.ServiceRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Charge un administrateur pour Spring Security.
 * Autorites : ROLE_<role>, plus SERVICE_<ESPACE> pour un gestionnaire affecte a un service.
 */
@Service
public class AdminUserDetailsService implements UserDetailsService {

    private final AdministrateurRepository administrateurRepository;
    private final ServiceRepository serviceRepository;

    public AdminUserDetailsService(AdministrateurRepository administrateurRepository,
                                   ServiceRepository serviceRepository) {
        this.administrateurRepository = administrateurRepository;
        this.serviceRepository = serviceRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identifiant) throws UsernameNotFoundException {
        Administrateur admin = administrateurRepository.findByIdentifiant(identifiant)
                .orElseThrow(() -> new UsernameNotFoundException("Administrateur introuvable"));

        List<GrantedAuthority> autorites = new ArrayList<>();
        autorites.add(new SimpleGrantedAuthority("ROLE_" + admin.getRole().name()));

        if (admin.getRole() == Role.ADMIN_SERVICE) {
            serviceRepository.findByAdminId(admin.getId())
                    .map(s -> EspaceGestionnaire.autoriteDe(s.getNom()))
                    .ifPresent(a -> autorites.add(new SimpleGrantedAuthority(a)));
        }

        return User.withUsername(admin.getIdentifiant())
                .password(admin.getMotDePasseHash())
                .authorities(autorites)
                .disabled(!admin.isActif())
                .build();
    }
}