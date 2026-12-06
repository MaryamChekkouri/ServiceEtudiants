package ma.universite.gestion_scolarite.security;

import ma.universite.gestion_scolarite.entity.Administrateur;
import ma.universite.gestion_scolarite.repository.AdministrateurRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class AdminUserDetailsService implements UserDetailsService {

    private final AdministrateurRepository administrateurRepository;

    public AdminUserDetailsService(AdministrateurRepository administrateurRepository) {
        this.administrateurRepository = administrateurRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String identifiant) throws UsernameNotFoundException {
        Administrateur admin = administrateurRepository.findByIdentifiant(identifiant)
                .orElseThrow(() -> new UsernameNotFoundException("Administrateur introuvable"));

        return User.withUsername(admin.getIdentifiant())
                .password(admin.getMotDePasseHash())
                .roles(admin.getRole().name())
                .disabled(!admin.isActif())
                .build();
    }
}