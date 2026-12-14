
package ma.universite.gestion_scolarite.service;

import ma.universite.gestion_scolarite.entity.*;
import ma.universite.gestion_scolarite.repository.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

@Service
public class SuiviService {

    private final DemandeRepository demandeRepository;
    private final CodeSuiviRepository codeRepository;
    private final JavaMailSender mailSender;

    private final SecureRandom random = new SecureRandom();

    private final BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

    @Value("${app.mail.from}")
    private String expediteur;

    public SuiviService(
            DemandeRepository demandeRepository,
            CodeSuiviRepository codeRepository,
            JavaMailSender mailSender) {

        this.demandeRepository = demandeRepository;
        this.codeRepository = codeRepository;
        this.mailSender = mailSender;
    }

    // ==================================================
    // 1. VERIFICATION DES TROIS CHAMPS DE L'ETUDIANT
    // ==================================================

    private Optional<Demande> rechercherDemande(
            String reference,
            String email,
            String numeroApogee,
            String cin) {

        return demandeRepository
                .findByReferenceSuivi(reference.trim())
                .filter(demande -> {

                    Etudiant etudiant = demande.getEtudiant();

                    return etudiant != null
                            && etudiant.getEmail()
                            .equalsIgnoreCase(email.trim())

                            && etudiant.getNumeroApogee()
                            .equals(numeroApogee.trim())

                            && etudiant.getCin()
                            .equalsIgnoreCase(cin.trim());
                });
    }

    // ==================================================
    // 2. ENVOYER UN CODE PAR EMAIL
    // ==================================================

    @Transactional
    public void envoyerCode(
            String reference,
            String email,
            String numeroApogee,
            String cin) {

        // Réponse neutre si les informations
        // ne correspondent à aucune demande.
        Optional<Demande> resultat = rechercherDemande(
                reference,
                email,
                numeroApogee,
                cin
        );

        if (resultat.isEmpty()) {
            return;
        }

        Demande demande = resultat.get();

        LocalDateTime maintenant = LocalDateTime.now();

        Optional<CodeSuivi> precedent =
                codeRepository
                        .findTopByIdDemandeOrderByDateEnvoiDesc(
                                demande.getId()
                        );

        // Limiter les demandes de code trop rapprochées.
        if (precedent.isPresent()
                && precedent.get().getDateEnvoi()
                .isAfter(maintenant.minusSeconds(60))) {
            return;
        }

        // Générer un code à six chiffres.
        String code = String.format(
                Locale.ROOT,
                "%06d",
                random.nextInt(1_000_000)
        );

        CodeSuivi nouveau = new CodeSuivi();

        nouveau.setEmpreinteCode(
                encoder.encode(code)
        );

        nouveau.setDateEnvoi(maintenant);

        nouveau.setDateExpiration(
                maintenant.plusMinutes(10)
        );

        nouveau.setNbTentatives(0);
        nouveau.setUtilise(false);

        nouveau.setIdEtudiant(
                demande.getEtudiant().getId()
        );

        nouveau.setIdDemande(
                demande.getId()
        );

        codeRepository.save(nouveau);

        // Envoyer le code à l'adresse de l'étudiant.
        Etudiant etudiant = demande.getEtudiant();

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(expediteur);
        message.setTo(etudiant.getEmail());

        message.setSubject(
                "Code de suivi - ENSA Tétouan"
        );

        message.setText(
                "Bonjour,\n\n"
                        + "Votre code de vérification est : "
                        + code
                        + "\n\nCe code expire dans 10 minutes."
                        + "\n\nAprès vérification, vous pourrez "
                        + "consulter toutes vos demandes."
                        + "\n\nENSA Tétouan"
        );

        try {
            mailSender.send(message);

        } catch (MailException exception) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Service email temporairement indisponible",
                    exception
            );
        }
    }

    // ==================================================
    // 3. VERIFIER LE CODE RECU PAR EMAIL
    // ==================================================

    // Pas de @Transactional ici afin que les tentatives
    // incorrectes enregistrées ne soient pas annulées
    // par l'exception envoyée au client.
    public Demande verifierCode(
            String reference,
            String email,
            String numeroApogee,
            String cin,
            String valeur) {

        // Vérifier la référence et les trois champs.
        Demande demande = rechercherDemande(
                reference,
                email,
                numeroApogee,
                cin
        ).orElseThrow(this::erreurCode);

        // Récupérer le dernier code envoyé.
        CodeSuivi code = codeRepository
                .findTopByIdDemandeOrderByDateEnvoiDesc(
                        demande.getId()
                )
                .orElseThrow(this::erreurCode);

        // Vérifier la validité du code.
        if (code.isUtilise()
                || code.getNbTentatives() >= 5
                || !code.getDateExpiration()
                .isAfter(LocalDateTime.now())) {

            throw erreurCode();
        }

        // Compter la tentative de vérification.
        code.setNbTentatives(
                code.getNbTentatives() + 1
        );

        // Vérifier le code avec BCrypt.
        if (!encoder.matches(
                valeur,
                code.getEmpreinteCode())) {

            codeRepository.saveAndFlush(code);

            throw erreurCode();
        }

        // Code correct : le marquer comme utilisé.
        code.setUtilise(true);

        codeRepository.saveAndFlush(code);

        // L'étudiant a prouvé qu'il possède
        // l'adresse email associée à la demande.
        return demande;
    }

    // ==================================================
    // 4. GESTION DES ERREURS
    // ==================================================

    private ResponseStatusException erreurCode() {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Code invalide ou expiré"
        );
    }
}
