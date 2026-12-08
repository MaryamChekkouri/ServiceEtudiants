
package ma.universite.gestion_scolarite.service;

import ma.universite.gestion_scolarite.entity.*;
import ma.universite.gestion_scolarite.repository.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
@Service
public class SuiviService {

    private final DemandeRepository demandeRepository;
    private final EtudiantRepository etudiantRepository;
    private final CodeSuiviRepository codeRepository;
    private final JavaMailSender mailSender;

    private final SecureRandom random = new SecureRandom();
    private final BCryptPasswordEncoder encoder =
            new BCryptPasswordEncoder();

    @Value("${app.mail.from}")
    private String expediteur;

    public SuiviService(
            DemandeRepository demandeRepository,
            EtudiantRepository etudiantRepository,
            CodeSuiviRepository codeRepository,
            JavaMailSender mailSender) {

        this.demandeRepository = demandeRepository;
        this.etudiantRepository = etudiantRepository;
        this.codeRepository = codeRepository;
        this.mailSender = mailSender;
    }

    private Optional<Demande> rechercherDemande(
            String reference, String email) {

        return demandeRepository
                .findByReferenceSuivi(reference.trim())
                .filter(demande -> etudiantRepository
                        .findById(demande.getIdEtudiant())
                        .map(etudiant ->
                                etudiant.getEmail().equalsIgnoreCase(
                                        email.trim()
                                )
                        )
                        .orElse(false)
                );
    }

    @Transactional
    public void envoyerCode(String reference, String email) {

        // Ne pas révéler si la référence existe ou non.
        Optional<Demande> resultat =
                rechercherDemande(reference, email);

        if (resultat.isEmpty()) {
            return;
        }

        Demande demande = resultat.get();
        LocalDateTime maintenant = LocalDateTime.now();

        Optional<CodeSuivi> precedent =
                codeRepository
                        .findTopByIdDemandeOrderByDateEnvoiDesc(
                                demande.getIdDemande()
                        );

        // Limiter les renvois trop rapprochés.
        if (precedent.isPresent() &&
                precedent.get().getDateEnvoi()
                        .isAfter(maintenant.minusSeconds(60))) {
            return;
        }

        String code = String.format(
                Locale.ROOT, "%06d", random.nextInt(1_000_000)
        );

        CodeSuivi nouveau = new CodeSuivi();

        nouveau.setEmpreinteCode(encoder.encode(code));
        nouveau.setDateEnvoi(maintenant);
        nouveau.setDateExpiration(
                maintenant.plusMinutes(10)
        );
        nouveau.setNbTentatives(0);
        nouveau.setUtilise(false);
        nouveau.setIdEtudiant(demande.getIdEtudiant());
        nouveau.setIdDemande(demande.getIdDemande());

        codeRepository.save(nouveau);

        Etudiant etudiant = etudiantRepository
                .findById(demande.getIdEtudiant())
                .orElseThrow();

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(expediteur);
        message.setTo(etudiant.getEmail());
        message.setSubject("Code de suivi - ENSA Tétouan");
        message.setText(
                "Votre code de vérification est : " + code +
                        "\nCe code expire dans 10 minutes."
        );


        try {
            mailSender.send(message);
            System.out.println("EMAIL ENVOYE AVEC SUCCES");

        } catch (org.springframework.mail.MailException e) {

            System.err.println("ERREUR ENVOI EMAIL : "
                    + e.getMessage());

            e.printStackTrace();

            throw e;
        }

    }

    // Pas de transaction englobante ici :
    // les tentatives incorrectes doivent rester enregistrées.
    public Demande verifierCode(
            String reference, String email, String valeur) {

        Demande demande = rechercherDemande(reference, email)
                .orElseThrow(() -> erreurCode());

        CodeSuivi code = codeRepository
                .findTopByIdDemandeOrderByDateEnvoiDesc(
                        demande.getIdDemande()
                )
                .orElseThrow(() -> erreurCode());

        if (code.isUtilise() ||
                code.getNbTentatives() >= 5 ||
                !code.getDateExpiration().isAfter(LocalDateTime.now())) {

            throw erreurCode();
        }

        code.setNbTentatives(code.getNbTentatives() + 1);

        if (!encoder.matches(valeur, code.getEmpreinteCode())) {
            codeRepository.saveAndFlush(code);
            throw erreurCode();
        }

        code.setUtilise(true);
        codeRepository.saveAndFlush(code);

        return demande;
    }

    private ResponseStatusException erreurCode() {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Code invalide ou expiré"
        );
    }
}
