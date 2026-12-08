
package ma.universite.gestion_scolarite.service;

import ma.universite.gestion_scolarite.dto.*;
import ma.universite.gestion_scolarite.entity.*;
import ma.universite.gestion_scolarite.repository.*;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class DemandeService {

    private final EtudiantRepository etudiantRepository;
    private final TypeDocumentRepository typeDocumentRepository;
    private final DemandeRepository demandeRepository;
    private final InformationSupplementaireRepository infoRepository;

    public DemandeService(
            EtudiantRepository etudiantRepository,
            TypeDocumentRepository typeDocumentRepository,
            DemandeRepository demandeRepository,
            InformationSupplementaireRepository infoRepository) {

        this.etudiantRepository = etudiantRepository;
        this.typeDocumentRepository = typeDocumentRepository;
        this.demandeRepository = demandeRepository;
        this.infoRepository = infoRepository;
    }

    @Transactional
    public DemandeResponse creer(CreationDemandeRequest request) {

        // 1. Vérifier l'identité de l'étudiant
        Etudiant etudiant = etudiantRepository
                .findByEmailAndNumeroApogeeAndCin(
                        request.email().trim().toLowerCase(Locale.ROOT),
                        request.numeroApogee().trim(),
                        request.cin().trim().toUpperCase(Locale.ROOT)
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Informations étudiantes incorrectes"
                ));

        // 2. Vérifier le type de document
        Long typeId = request.idTypeDocument();

        if (!typeDocumentRepository.existsById(typeId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Type de document invalide"
            );
        }

        // 3. Vérifier les champs supplémentaires
        Map<String, String> informations = request.informations();

        List<String> champsAttendus = switch (typeId.intValue()) {
            case 1 -> List.of("annee");
            case 2 -> List.of("formation", "anneeReussite");
            case 3 -> List.of("semestre");
            case 4 -> List.of(
                    "entreprise", "encadrant", "dateDebut", "dateFin"
            );
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Document non pris en charge"
            );
        };

        if (informations == null ||
                !informations.keySet().equals(
                        new HashSet<>(champsAttendus))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Champs supplémentaires invalides"
            );
        }

        for (String champ : champsAttendus) {
            String valeur = informations.get(champ);

            if (valeur == null || valeur.isBlank()
                    || valeur.length() > 1000) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Informations complémentaires invalides"
                );
            }
        }

        // 4. Vérifications spécifiques
        if (typeId == 3L &&
                !informations.get("semestre").matches("S[1-6]")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Semestre invalide"
            );
        }

        if (typeId == 4L) {
            try {
                LocalDate debut = LocalDate.parse(
                        informations.get("dateDebut")
                );

                LocalDate fin = LocalDate.parse(
                        informations.get("dateFin")
                );

                if (fin.isBefore(debut)) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Dates de stage invalides"
                    );
                }
            } catch (DateTimeParseException exception) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Format des dates invalide"
                );
            }
        }

        // 5. Créer la demande
        Demande demande = new Demande();

        demande.setReferenceSuivi(
                "REF-" + UUID.randomUUID().toString()
                        .toUpperCase(Locale.ROOT)
        );

        demande.setDateSoumission(LocalDateTime.now());
        demande.setEtat(EtatDemande.EN_ATTENTE);
        demande.setIdEtudiant(etudiant.getIdEtudiant());
        demande.setIdTypeDocument(typeId);

        Demande enregistree = demandeRepository.save(demande);

        // 6. Enregistrer les informations supplémentaires
        for (String champ : champsAttendus) {
            InformationSupplementaire info =
                    new InformationSupplementaire();

            info.setNomChamp(champ);
            info.setValeur(informations.get(champ).trim());
            info.setIdDemande(enregistree.getIdDemande());

            infoRepository.save(info);
        }

        return new DemandeResponse(
                enregistree.getReferenceSuivi(),
                enregistree.getEtat().name()
        );
    }
}
