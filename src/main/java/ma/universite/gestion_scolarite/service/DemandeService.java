package ma.universite.gestion_scolarite.service;

import ma.universite.gestion_scolarite.dto.*;
import ma.universite.gestion_scolarite.entity.*;
import ma.universite.gestion_scolarite.repository.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class DemandeService {

    private static final Logger LOG = LoggerFactory.getLogger(DemandeService.class);

    private static final DateTimeFormatter MOIS =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.FRENCH);

    private final EtudiantRepository etudiantRepository;
    private final TypeDocumentRepository typeDocumentRepository;
    private final DemandeRepository demandeRepository;
    private final InformationSupplementaireRepository infoRepository;
    private final StagePieceJointeService pieceJointeService;
    private final EmailEtudiantService emailService;

    public DemandeService(
            EtudiantRepository etudiantRepository,
            TypeDocumentRepository typeDocumentRepository,
            DemandeRepository demandeRepository,
            InformationSupplementaireRepository infoRepository,
            StagePieceJointeService pieceJointeService,
            EmailEtudiantService emailService) {

        this.etudiantRepository = etudiantRepository;
        this.typeDocumentRepository = typeDocumentRepository;
        this.demandeRepository = demandeRepository;
        this.infoRepository = infoRepository;
        this.pieceJointeService = pieceJointeService;
        this.emailService = emailService;
    }

    // Demandes classiques sans pièce jointe.
    @Transactional
    public DemandeResponse creer(CreationDemandeRequest request) {
        return creerInterne(request, null);
    }

    // Convention de stage avec pièce jointe obligatoire.
    @Transactional
    public DemandeResponse creerAvecPiece(
            CreationDemandeRequest request,
            MultipartFile pieceJointe) {

        return creerInterne(request, pieceJointe);
    }

    // Logique commune de création.
    private DemandeResponse creerInterne(
            CreationDemandeRequest request,
            MultipartFile pieceJointe) {

        // 1. Vérifier l'identité de l'étudiant.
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

        // 2. Vérifier le type de document.
        Long typeId = request.idTypeDocument();

        if (typeId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Type de document obligatoire"
            );
        }

        TypeDocument typeDocument = typeDocumentRepository
                .findById(typeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Type de document invalide"
                ));

        // 3. Vérifier la pièce jointe.
        if (typeId.equals(4L)) {

            // Convention de stage :
            // une pièce jointe est obligatoire.
            pieceJointeService.valider(pieceJointe);

        } else if (pieceJointe != null && !pieceJointe.isEmpty()) {

            // Les autres documents ne nécessitent pas
            // de pièce jointe dans cette version.
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pièce jointe réservée aux conventions de stage"
            );
        }

        // 4. Vérifier les informations supplémentaires.
        Map<String, String> informations = request.informations();

        List<String> champsAttendus = switch (typeId.intValue()) {

            case 1 -> List.of("annee");

            case 2 -> List.of(
                    "formation",
                    "anneeReussite"
            );

            case 3 -> List.of("semestre");

            case 4 -> List.of(
                    "entreprise",
                    "encadrant",
                    "sujet",
                    "dateDebut",
                    "dateFin"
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

            if (valeur == null ||
                    valeur.isBlank() ||
                    valeur.length() > 1000) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Informations complémentaires invalides"
                );
            }
        }

        // 5. Vérifications spécifiques.
        if (typeId.equals(3L) &&
                !informations.get("semestre").matches("S[1-6]")) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Semestre invalide"
            );
        }

        // Vérification des dates de stage.
        if (typeId.equals(4L)) {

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

        // Refuser une demande déjà faite pour la même période.
        verifierDoublon(etudiant, typeDocument, informations);

        // 6. Créer la demande.
        Demande demande = new Demande();

        demande.setReferenceSuivi(
                "REF-" + UUID.randomUUID()
                        .toString()
                        .toUpperCase(Locale.ROOT)
        );

        demande.setDateSoumission(LocalDateTime.now());
        demande.setEtat(EtatDemande.EN_ATTENTE);
        demande.setEtudiant(etudiant);
        demande.setTypeDocument(typeDocument);

        Demande enregistree = demandeRepository.save(demande);

        // 7. Enregistrer les informations supplémentaires.
        for (String champ : champsAttendus) {

            InformationSupplementaire info =
                    new InformationSupplementaire(
                            champ,
                            informations.get(champ).trim(),
                            enregistree
                    );

            infoRepository.save(info);
        }

        // 8. Enregistrer la pièce jointe de stage.
        if (typeId.equals(4L)) {

            pieceJointeService.enregistrer(
                    enregistree,
                    pieceJointe
            );
        }

        // 9. Envoyer la référence par e-mail, une fois la demande bien enregistrée.
        envoyerReferenceApresEnregistrement(enregistree, etudiant, typeDocument);

        // 10. Retourner la référence de suivi.
        return new DemandeResponse(
                enregistree.getReferenceSuivi(),
                enregistree.getEtat().name()
        );
    }

    /**
     * L'e-mail part après le commit : si l'envoi échoue, la demande reste enregistrée
     * (la référence est de toute façon affichée à l'écran).
     */
    private void envoyerReferenceApresEnregistrement(
            Demande demande, Etudiant etudiant, TypeDocument typeDocument) {

        String destinataire = etudiant.getEmail();
        String reference = demande.getReferenceSuivi();
        String document = typeDocument.getLibelle();
        String nom = etudiant.getPrenom() + " " + etudiant.getNom();

        // La filière vient de la base de données, l'étudiant ne la saisit pas.
        String filiere = etudiant.getFiliere();
        String ligneFiliere = filiere == null || filiere.isBlank()
                ? ""
                : "Filière : " + filiere.trim() + "\n";

        Runnable envoi = () -> {
            try {
                emailService.envoyerMessage(
                        destinataire,
                        "Votre demande de " + document + " - " + reference,
                        "Bonjour " + nom + ",\n\n"
                                + "Votre demande de " + document + " a bien été enregistrée.\n\n"
                                + ligneFiliere
                                + "Référence de suivi : " + reference + "\n\n"
                                + "Conservez cette référence : elle vous permet de suivre vos demandes "
                                + "et de déposer une réclamation sur l'espace étudiant.\n\n"
                                + "Cordialement,\nENSA Tétouan, services administratifs"
                );
            } catch (Exception e) {
                LOG.warn("Envoi de la référence {} impossible : {}", reference, e.getMessage());
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    envoi.run();
                }
            });
        } else {
            envoi.run();
        }
    }

    /**
     * Règles anti-doublon : la "période" dépend du type de document.
     * Une demande refusée ne bloque jamais (l'étudiant peut refaire sa demande).
     *
     * - Attestation de scolarité : une seule par année universitaire.
     * - Attestation de réussite  : une seule par année de réussite.
     * - Relevé de notes          : un seul par semestre.
     * - Convention de stage      : pas deux conventions qui touchent le même mois.
     */
    private void verifierDoublon(Etudiant etudiant, TypeDocument type, Map<String, String> informations) {

        int typeId = type.getId().intValue();

        for (Demande existante : demandeRepository.findByEtudiant_IdOrderByDateSoumissionDesc(etudiant.getId())) {

            if (!existante.getTypeDocument().getId().equals(type.getId())
                    || existante.getEtat() == EtatDemande.REFUSEE) {
                continue;
            }

            Map<String, String> infosExistantes = new HashMap<>();
            infoRepository.findByDemande_Id(existante.getId())
                    .forEach(i -> infosExistantes.put(i.getNomChamp(), i.getValeur()));

            String ref = " (référence " + existante.getReferenceSuivi() + ")";

            switch (typeId) {

                case 1 -> {
                    String annee = informations.get("annee").trim();
                    if (memeAnnee(annee, valeur(infosExistantes, "annee"))) {
                        throw doublon("Vous avez déjà demandé une attestation de scolarité pour "
                                + annee + ref + ".");
                    }
                }

                case 2 -> {
                    String annee = informations.get("anneeReussite").trim();
                    if (memeAnnee(annee, valeur(infosExistantes, "anneeReussite"))) {
                        throw doublon("Vous avez déjà demandé une attestation de réussite pour "
                                + annee + ref + ".");
                    }
                }

                case 3 -> {
                    String semestre = informations.get("semestre");
                    if (semestre.equals(valeur(infosExistantes, "semestre"))) {
                        throw doublon("Vous avez déjà demandé le relevé de notes du semestre "
                                + semestre + ref + ".");
                    }
                }

                case 4 -> {
                    YearMonth debut = YearMonth.from(LocalDate.parse(informations.get("dateDebut")));
                    YearMonth fin = YearMonth.from(LocalDate.parse(informations.get("dateFin")));
                    YearMonth[] autre = moisDuStage(infosExistantes);

                    // Les deux stages ont au moins un mois en commun.
                    if (autre != null && !debut.isAfter(autre[1]) && !autre[0].isAfter(fin)) {
                        YearMonth commun = debut.isAfter(autre[0]) ? debut : autre[0];
                        throw doublon("Vous avez déjà une convention de stage qui couvre "
                                + commun.format(MOIS) + ref + ". Une seule convention est possible par mois.");
                    }
                }

                default -> {
                    // Pas de règle pour les autres documents.
                }
            }
        }
    }

    /** Compare deux années sans tenir compte du séparateur : 2026-2027, 2026/2027, 2026 2027. */
    private boolean memeAnnee(String a, String b) {
        String chiffresA = a.replaceAll("\\D", "");
        String chiffresB = b.replaceAll("\\D", "");
        return chiffresA.isEmpty() ? a.equalsIgnoreCase(b) : chiffresA.equals(chiffresB);
    }

    private String valeur(Map<String, String> infos, String champ) {
        String v = infos.get(champ);
        return v == null ? "" : v.trim();
    }

    /** Premier et dernier mois d'une convention existante, ou null si les dates sont illisibles. */
    private YearMonth[] moisDuStage(Map<String, String> infos) {
        try {
            return new YearMonth[]{
                    YearMonth.from(LocalDate.parse(valeur(infos, "dateDebut"))),
                    YearMonth.from(LocalDate.parse(valeur(infos, "dateFin")))
            };
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private ResponseStatusException doublon(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}