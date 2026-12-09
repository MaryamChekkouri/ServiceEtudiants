package ma.universite.gestion_scolarite;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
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

    @Test
    void laRacineRedirigeVersLaPageDeConnexion() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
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
                .andExpect(status().isOk());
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
}
