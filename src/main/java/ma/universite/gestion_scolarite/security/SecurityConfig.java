
package ma.universite.gestion_scolarite.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                .authorizeHttpRequests(auth -> auth

                        // 1. Pages publiques de l'espace étudiant
                        .requestMatchers(
                                "/",
                                "/suivi",
                                "/confirmation",
                                "/reclamation",
                                "/login",
                                "/error"
                        ).permitAll()

                        // 2. Fichiers CSS, JavaScript et images
                        .requestMatchers(
                                "/css/**",
                                "/js/**",
                                "/images/**",
                                "/favicon.ico"
                        ).permitAll()

                        // 3. Création des demandes étudiantes
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/etudiant/demandes"
                        ).permitAll()

                        // 4. Envoi et vérification du code de suivi
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/etudiant/suivi/demander-code",
                                "/api/etudiant/suivi/verifier-code"
                        ).permitAll()

                        // 5. Consultation après vérification email
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/etudiant/suivi/etat"
                        ).permitAll()

                        // 6. Consultation des réclamations
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/etudiant/reclamations"
                        ).permitAll()

                        // 7. Création des réclamations
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/etudiant/reclamations"
                        ).permitAll()

                        // 8. Toutes les autres routes protégées
                        .anyRequest().authenticated()
                )

                // Désactiver HTTP Basic
                .httpBasic(AbstractHttpConfigurer::disable)

                // Conserver la connexion par formulaire
                .formLogin(Customizer.withDefaults());

        return http.build();
    }
}
