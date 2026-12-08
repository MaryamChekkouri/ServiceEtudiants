package ma.universite.gestion_scolarite;

import java.time.LocalDateTime;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.entity.Etudiant;
import ma.universite.gestion_scolarite.entity.InformationSupplementaire;
import ma.universite.gestion_scolarite.entity.MotifReclamation;
import ma.universite.gestion_scolarite.entity.Reclamation;
import ma.universite.gestion_scolarite.entity.Service;
import ma.universite.gestion_scolarite.entity.StatutReclamation;
import ma.universite.gestion_scolarite.entity.TypeDocument;
import ma.universite.gestion_scolarite.repository.InformationSupplementaireRepository;
import ma.universite.gestion_scolarite.repository.ReclamationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class StageRelationsJpaTests {

    @Autowired
    private TestEntityManager entityManager;
    @Autowired
    private InformationSupplementaireRepository informationRepository;
    @Autowired
    private ReclamationRepository reclamationRepository;

    @Test
    void conventionRelieLeStageALetudiantAuServiceEtAuxReclamations() {
        Service service = new Service();
        service.setNom("Convention de stage");
        entityManager.persist(service);

        TypeDocument typeDocument = new TypeDocument();
        typeDocument.setLibelle("Convention de stage");
        typeDocument.setService(service);
        entityManager.persist(typeDocument);

        Etudiant etudiant = new Etudiant();
        etudiant.setNom("Benali");
        etudiant.setPrenom("Sara");
        etudiant.setEmail("sara@example.test");
        etudiant.setNumeroApogee("A12345");
        etudiant.setCin("AB123456");
        entityManager.persist(etudiant);

        Demande demande = new Demande();
        demande.setReferenceSuivi("STAGE-TEST-1");
        demande.setDateSoumission(LocalDateTime.now());
        demande.setEtat(EtatDemande.EN_ATTENTE);
        demande.setEtudiant(etudiant);
        demande.setTypeDocument(typeDocument);
        entityManager.persist(demande);

        entityManager.persist(new InformationSupplementaire(
                "Entreprise d'accueil", "Atelier Exemple", demande));

        Reclamation reclamation = new Reclamation();
        reclamation.setDemande(demande);
        reclamation.setMotif(MotifReclamation.RETARD);
        reclamation.setMessage("Ma convention est en attente.");
        reclamation.setStatut(StatutReclamation.EN_ATTENTE);
        entityManager.persist(reclamation);
        entityManager.flush();
        entityManager.clear();

        var informations = informationRepository.findByDemande_Id(demande.getId());
        var reclamations = reclamationRepository
                .findByDemande_TypeDocument_Service_NomOrderByDateCreationDesc("Convention de stage");

        assertThat(informations).hasSize(1);
        assertThat(informations.get(0).getDemande().getReferenceSuivi()).isEqualTo("STAGE-TEST-1");
        assertThat(reclamations).hasSize(1);
        assertThat(reclamations.get(0).getDemande().getEtudiant().getEmail())
                .isEqualTo("sara@example.test");
        assertThat(reclamations.get(0).getDemande().getTypeDocument().getService().getNom())
                .isEqualTo("Convention de stage");
    }
}
