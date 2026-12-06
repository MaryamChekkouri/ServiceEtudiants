package ma.universite.gestion_scolarite.config;

import java.security.SecureRandom;
import java.util.Base64;

import ma.universite.gestion_scolarite.entity.Administrateur;
import ma.universite.gestion_scolarite.entity.Role;
import ma.universite.gestion_scolarite.repository.AdministrateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final AdministrateurRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String identifiant;
    private final String motDePasse;

    public AdminInitializer(AdministrateurRepository repository,
                            PasswordEncoder passwordEncoder,
                            @Value("${app.admin.identifiant:admin}") String identifiant,
                            @Value("${app.admin.password:}") String motDePasse) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.identifiant = identifiant;
        this.motDePasse = motDePasse;
    }

    @Override
    public void run(String... args) {
        if (repository.existsByRole(Role.ADMIN_GENERAL)) {
            return;
        }
        String mdp = motDePasse;
        boolean genere = mdp == null || mdp.isBlank();
        if (genere) {
            byte[] bytes = new byte[12];
            new SecureRandom().nextBytes(bytes);
            mdp = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        }
        repository.save(new Administrateur(identifiant, passwordEncoder.encode(mdp), Role.ADMIN_GENERAL, true));
        if (genere) {
            log.warn("Administrateur général créé : identifiant='{}', mot de passe généré='{}' (à changer)", identifiant, mdp);
        } else {
            log.info("Administrateur général '{}' créé.", identifiant);
        }
    }
}