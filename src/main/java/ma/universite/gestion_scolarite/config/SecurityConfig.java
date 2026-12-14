package ma.universite.gestion_scolarite.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Admin general -> /admin ; gestionnaire -> /gestionnaire (qui l'oriente vers son espace). */

    @Bean
    public AuthenticationSuccessHandler roleBasedSuccessHandler() {
        return (request, response, authentication) -> {

            boolean general = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN_GENERAL"));

            boolean gestionnaireAttestations = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("SERVICE_ATTESTATIONS"));

            if (general) {
                response.sendRedirect(request.getContextPath() + "/admin");

            } else if (gestionnaireAttestations) {
                response.sendRedirect(request.getContextPath()
                        + "/gestionnaire/dashboard");

            } else {
                response.sendRedirect(request.getContextPath()
                        + "/gestionnaire");
            }
        };
    }


    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   AuthenticationSuccessHandler successHandler) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Espace etudiant : public (sans compte)
                        .requestMatchers("/", "/suivi", "/confirmation", "/reclamation",
                                "/demandes/**", "/reclamations/**").permitAll()
                        .requestMatchers("/login", "/error", "/css/**", "/js/**",
                                "/images/**", "/favicon.ico").permitAll()
                        // Les contrôleurs vérifient la session pour les données de suivi et réclamation.
                        .requestMatchers(HttpMethod.POST, "/api/etudiant/demandes",
                                "/api/etudiant/suivi/demander-code",
                                "/api/etudiant/suivi/verifier-code",
                                "/api/etudiant/reclamations").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/etudiant/suivi/etat",
                                "/api/etudiant/reclamations").permitAll()
                        // Administration generale
                        .requestMatchers("/admin/**").hasRole("ADMIN_GENERAL")
                        // Un gestionnaire n'accede qu'a l'espace de son service
                        .requestMatchers("/gestionnaire/attestations/**").hasAuthority("SERVICE_ATTESTATIONS")
                        .requestMatchers("/gestionnaire/releves/**").hasAuthority("SERVICE_RELEVES")
                        .requestMatchers("/gestionnaire/stages/**").hasAuthority("SERVICE_STAGES")
                        .requestMatchers("/gestionnaire/**").hasRole("ADMIN_SERVICE")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/etudiant/identite/verifier",
                                "/api/etudiant/suivi/selectionner-demande"
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/etudiant/suivi/mes-demandes"
                        ).permitAll()

                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .successHandler(successHandler)
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll());
        return http.build();
    }
}