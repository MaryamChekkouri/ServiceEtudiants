package ma.universite.gestion_scolarite;

import java.time.LocalDateTime;

import ma.universite.gestion_scolarite.entity.Demande;
import ma.universite.gestion_scolarite.entity.EtatDemande;
import ma.universite.gestion_scolarite.entity.Etudiant;
import ma.universite.gestion_scolarite.entity.Service;
import ma.universite.gestion_scolarite.entity.TypeDocument;
import ma.universite.gestion_scolarite.repository.DemandeRepository;
import ma.universite.gestion_scolarite.repository.EtudiantRepository;
import ma.universite.gestion_scolarite.repository.ServiceRepository;
import ma.universite.gestion_scolarite.repository.TypeDocumentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:stage-access;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class StageSecurityTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ServiceRepository serviceRepository;
    @Autowired
    private TypeDocumentRepository typeDocumentRepository;
    @Autowired
    private EtudiantRepository etudiantRepository;
    @Autowired
    private DemandeRepository demandeRepository;

    @Test
    void laRacineAfficheLeFormulaireEtudiant() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "SERVICE_ATTESTATIONS")
    void leGestionnaireDesAttestationsNePeutPasAccederAuxStages() throws Exception {
        mockMvc.perform(get("/gestionnaire/stages/dashboard"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = "SERVICE_STAGES")
    void leGestionnaireDesStagesPeutAccederAuTableauDeBord() throws Exception {
        mockMvc.perform(get("/gestionnaire/stages/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Demandes par type de document"))))
                .andExpect(content().string(not(containsString("Réclamations par type de document"))));
    }

    @Test
    @WithMockUser(authorities = "SERVICE_RELEVES")
    void leTableauDeBordDesRelevesMasqueLesRepartitionsParDocument() throws Exception {
        mockMvc.perform(get("/gestionnaire/releves/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Demandes par type de document"))))
                .andExpect(content().string(not(containsString("Réclamations par type de document"))));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN_SERVICE", "SERVICE_ATTESTATIONS"})
    void leTableauDeBordDesAttestationsConserveLesRepartitionsParDocument() throws Exception {
        mockMvc.perform(get("/gestionnaire/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Demandes par type de document")))
                .andExpect(content().string(containsString("Réclamations par type de document")));
    }

    @Test
    @WithMockUser(authorities = "SERVICE_STAGES")
    void lesPagesDeDemandesEtReclamationsSontRendues() throws Exception {
        mockMvc.perform(get("/gestionnaire/stages"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/gestionnaire/stages/historique"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/gestionnaire/stages/reclamations"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = "SERVICE_STAGES")
    void lesListesDeStagesNaffichentPasLaColonneDocument() throws Exception {
        mockMvc.perform(get("/gestionnaire/stages"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<th>Document</th>"))));

        mockMvc.perform(get("/gestionnaire/stages/historique"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<th>Type</th>"))));
    }

    @Test
    @WithMockUser(authorities = "SERVICE_RELEVES")
    void lesListesDeRelevesNaffichentPasLaColonneDocument() throws Exception {
        mockMvc.perform(get("/gestionnaire/releves"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<th>Document</th>"))));

        mockMvc.perform(get("/gestionnaire/releves/historique"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<th>Type</th>"))));
    }

    @Test
    @WithMockUser(authorities = "SERVICE_ATTESTATIONS")
    void laListeDesAttestationsConserveLaColonneDocument() throws Exception {
        mockMvc.perform(get("/gestionnaire/attestations"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<th>Document</th>")));
    }

    @Test
    @WithMockUser(authorities = "SERVICE_STAGES")
    void leDetailDeStageUtiliseLaPresentationDesAutresEspaces() throws Exception {
        Service service = new Service();
        service.setNom("Convention de stage");
        service = serviceRepository.save(service);

        TypeDocument typeDocument = new TypeDocument();
        typeDocument.setLibelle("Convention de stage");
        typeDocument.setService(service);
        typeDocument = typeDocumentRepository.save(typeDocument);

        Etudiant etudiant = new Etudiant();
        etudiant.setNom("Benali");
        etudiant.setPrenom("Sara");
        etudiant.setEmail("stage-detail@example.test");
        etudiant.setNumeroApogee("STAGE-DETAIL-1");
        etudiant.setCin("STG001");
        etudiant = etudiantRepository.save(etudiant);

        Demande demande = new Demande();
        demande.setReferenceSuivi("STAGE-DETAIL-1");
        demande.setDateSoumission(LocalDateTime.now());
        demande.setEtat(EtatDemande.EN_ATTENTE);
        demande.setEtudiant(etudiant);
        demande.setTypeDocument(typeDocument);
        demande = demandeRepository.saveAndFlush(demande);

        mockMvc.perform(get("/gestionnaire/stages/{id}", demande.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Détail de la demande")))
                .andExpect(content().string(containsString("Informations générales")))
                .andExpect(content().string(containsString("En attente")))
                .andExpect(content().string(containsString("Télécharger la convention")))
                .andExpect(content().string(containsString("Traiter la demande")));
    }
}
