package ma.universite.gestion_scolarite.config;

import java.util.Optional;

import ma.universite.gestion_scolarite.entity.Administrateur;
import ma.universite.gestion_scolarite.entity.Role;
import ma.universite.gestion_scolarite.repository.AdministrateurRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminInitializerTests {

    @Test
    void reinitialiseSeulementLeMotDePasseDuCompteAdministrateur() {
        AdministrateurRepository repository = mock(AdministrateurRepository.class);
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        Administrateur administrateur =
                new Administrateur("admin", "ancien-hash", Role.ADMIN_GENERAL, true);
        when(repository.findByIdentifiant("admin")).thenReturn(Optional.of(administrateur));

        AdminInitializer initializer = new AdminInitializer(
                repository, passwordEncoder, "admin", "nouveau-secret", true);
        initializer.run();

        assertNotEquals("nouveau-secret", administrateur.getMotDePasseHash());
        assertTrue(passwordEncoder.matches("nouveau-secret", administrateur.getMotDePasseHash()));
        verify(repository).save(administrateur);
    }

    @Test
    void refuseLaReinitialisationSiLeMotDePasseEstVide() {
        AdministrateurRepository repository = mock(AdministrateurRepository.class);
        AdminInitializer initializer = new AdminInitializer(
                repository, new BCryptPasswordEncoder(), "admin", " ", true);

        assertThrows(IllegalStateException.class, initializer::run);
        verify(repository, never()).findByIdentifiant("admin");
    }

    @Test
    void creeLePremierAdministrateurSiAucunNexiste() {
        AdministrateurRepository repository = mock(AdministrateurRepository.class);
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        when(repository.findByIdentifiant("admin")).thenReturn(Optional.empty());
        when(repository.existsByRole(Role.ADMIN_GENERAL)).thenReturn(false);

        AdminInitializer initializer = new AdminInitializer(
                repository, passwordEncoder, "admin", "nouveau-secret", true);
        initializer.run();

        verify(repository).save(org.mockito.ArgumentMatchers.argThat(compte ->
                compte.getIdentifiant().equals("admin")
                        && compte.getRole() == Role.ADMIN_GENERAL
                        && passwordEncoder.matches("nouveau-secret", compte.getMotDePasseHash())));
    }

    @Test
    void reinitialiseAussiLeMotDePasseDuGestionnaireDeService() {
        AdministrateurRepository repository = mock(AdministrateurRepository.class);
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        Administrateur gestionnaire =
                new Administrateur("gest_stages", "ancien-hash", Role.ADMIN_SERVICE, true);
        when(repository.findByIdentifiant("gest_stages")).thenReturn(Optional.of(gestionnaire));

        AdminInitializer initializer = new AdminInitializer(
                repository, passwordEncoder, "gest_stages", "nouveau-secret", true);
        initializer.run();

        assertTrue(passwordEncoder.matches("nouveau-secret", gestionnaire.getMotDePasseHash()));
        verify(repository).save(gestionnaire);
    }

    @Test
    void refuseDeCreerUnDoublonSiUnAdministrateurExisteSousUnAutreIdentifiant() {
        AdministrateurRepository repository = mock(AdministrateurRepository.class);
        when(repository.findByIdentifiant("admin")).thenReturn(Optional.empty());
        when(repository.existsByRole(Role.ADMIN_GENERAL)).thenReturn(true);

        AdminInitializer initializer = new AdminInitializer(
                repository, new BCryptPasswordEncoder(), "admin", "nouveau-secret", true);

        assertThrows(IllegalStateException.class, initializer::run);
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
