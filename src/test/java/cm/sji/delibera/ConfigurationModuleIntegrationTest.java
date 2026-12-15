package cm.sji.delibera;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import cm.sji.delibera.bootstrap.DemoSeeder;
import cm.sji.delibera.identity.repo.AssignmentRepository;
import cm.sji.delibera.identity.repo.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:delibera-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "delibera.demo.enabled=true"
})
@AutoConfigureMockMvc
class ConfigurationModuleIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private DemoSeeder demoSeeder;

    @Autowired
    private UserRepository users;

    @Autowired
    private AssignmentRepository assignments;

    @Test
    void anonymousAccessIsRejected() throws Exception {
        mvc.perform(get("/api/v1/rules")).andExpect(status().isUnauthorized());
    }

    @Test
    void existingDemoDatasetGetsTheAdditionalSjmAccountsIdempotently() throws Exception {
        removeDemoAccount("gestionnaire@sjm.cm");
        removeDemoAccount("auditeur@sjm.cm");
        removeDemoAccount("etudiant.demo@sji.cm");
        demoSeeder.run(new DefaultApplicationArguments());
        demoSeeder.run(new DefaultApplicationArguments());

        assertUserScope("president@sjm.cm", "JURY_PRESIDENT", "SJM");
        assertUserScope("jury@sjm.cm", "JURY_MEMBER", "SJM");
        assertUserScope("direction@sjm.cm", "DIRECTION", "SJM");
        assertUserScope("gestionnaire@sjm.cm", "ACADEMIC_MANAGER", "SJM");
        assertUserScope("auditeur@sjm.cm", "AUDITOR", "SJM");
        assertUserScope("etudiant.demo@sjm.cm", "STUDENT", "SJM");
        assertUserScope("etudiant.demo@sji.cm", "STUDENT", "SJI");

        String student = login("etudiant.demo@sjm.cm");
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentMatricule").value("2223m148"))
                .andExpect(jsonPath("$.permissions").value(org.hamcrest.Matchers.contains("DOCUMENT_READ")));
        mvc.perform(get("/api/v1/sessions").header("Authorization", bearer(student)))
                .andExpect(status().isForbidden());
    }

    @Test
    void everyDemoAccountCanLogInOnlyWithinItsAssignedSchool() throws Exception {
        String admin = login("admin@delibera.cm");
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles").value(org.hamcrest.Matchers.contains("ADMIN")));

        assertUserScope("gestionnaire@sji.cm", "ACADEMIC_MANAGER", "SJI");
        assertUserScope("president@sji.cm", "JURY_PRESIDENT", "SJI");
        assertUserScope("jury@sji.cm", "JURY_MEMBER", "SJI");
        assertUserScope("auditeur@sji.cm", "AUDITOR", "SJI");
        assertUserScope("direction@sji.cm", "DIRECTION", "SJI");
        assertUserScope("etudiant.demo@sji.cm", "STUDENT", "SJI");
        assertUserScope("gestionnaire@sjm.cm", "ACADEMIC_MANAGER", "SJM");
        assertUserScope("president@sjm.cm", "JURY_PRESIDENT", "SJM");
        assertUserScope("jury@sjm.cm", "JURY_MEMBER", "SJM");
        assertUserScope("auditeur@sjm.cm", "AUDITOR", "SJM");
        assertUserScope("direction@sjm.cm", "DIRECTION", "SJM");
        assertUserScope("etudiant.demo@sjm.cm", "STUDENT", "SJM");

        String sjiStudent = login("etudiant.demo@sji.cm");
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(sjiStudent)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentMatricule").value("2223i148"))
                .andExpect(jsonPath("$.permissions").value(org.hamcrest.Matchers.contains("DOCUMENT_READ")));
    }

    @Test
    void userDirectoryIsScopedToTheAuthenticatedSchools() throws Exception {
        String sjiManager = login("gestionnaire@sji.cm");
        MvcResult sjiResult = mvc.perform(get("/api/v1/users").header("Authorization", bearer(sjiManager)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode sjiUsers = mapper.readTree(sjiResult.getResponse().getContentAsString());
        assertThat(sjiUsers.get("total").asInt()).isGreaterThanOrEqualTo(6);
        for (JsonNode item : sjiUsers.get("items")) {
            assertThat(item.get("establishments").toString()).contains("SJI").doesNotContain("SJM");
        }
        mvc.perform(get("/api/v1/users")
                        .param("establishmentCode", "SJM")
                        .header("Authorization", bearer(sjiManager)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("CROSS_ESTABLISHMENT"));

        String sjmManager = login("gestionnaire@sjm.cm");
        MvcResult sjmResult = mvc.perform(get("/api/v1/users").header("Authorization", bearer(sjmManager)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode sjmUsers = mapper.readTree(sjmResult.getResponse().getContentAsString());
        assertThat(sjmUsers.get("total").asInt()).isGreaterThanOrEqualTo(6);
        for (JsonNode item : sjmUsers.get("items")) {
            assertThat(item.get("establishments").toString()).contains("SJM").doesNotContain("SJI");
        }
    }

    @Test
    void studentRoleAssignmentRequiresAStudentMatricule() throws Exception {
        String admin = login("admin@delibera.cm");
        MvcResult created = mvc.perform(post("/api/v1/users")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "student-%s@example.test",
                                  "displayName": "Étudiant sans matricule",
                                  "status": "ACTIVE",
                                  "mfaEnabled": false,
                                  "backupAccount": false
                                }
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andReturn();
        String userId = mapper.readTree(created.getResponse().getContentAsString()).get("id").asText();

        mvc.perform(post("/api/v1/assignments")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":"%s","roleCode":"STUDENT","establishmentCode":"SJI"}
                                """.formatted(userId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("STUDENT_MATRICULE_REQUIRED"));
    }

    @Test
    void userCrudIsPermissionGuardedAndDeletionPreservesHistory() throws Exception {
        String admin = login("admin@delibera.cm");
        String email = "crud-" + UUID.randomUUID() + "@example.test";
        String password = "LocalBackup!2026";
        MvcResult created = mvc.perform(post("/api/v1/users")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "displayName": "Compte à modifier",
                                  "studentMatricule": "TEMP123",
                                  "status": "ACTIVE",
                                  "mfaEnabled": false,
                                  "backupAccount": true,
                                  "backupPassword": "%s"
                                }
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode user = mapper.readTree(created.getResponse().getContentAsString());
        String userId = user.get("id").asText();

        mvc.perform(post("/api/v1/assignments")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":"%s","roleCode":"JURY_MEMBER","establishmentCode":"SJI"}
                                """.formatted(userId)))
                .andExpect(status().isOk());
        String userToken = login(email, password);

        String updatedEmail = "updated-" + UUID.randomUUID() + "@example.test";
        mvc.perform(patch("/api/v1/users/{id}", userId)
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "displayName": "Compte modifié",
                                  "studentMatricule": "2223i148",
                                  "mfaEnabled": true
                                }
                                """.formatted(updatedEmail)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(updatedEmail))
                .andExpect(jsonPath("$.name").value("Compte modifié"))
                .andExpect(jsonPath("$.studentMatricule").value("2223i148"))
                .andExpect(jsonPath("$.roles").value(org.hamcrest.Matchers.contains("JURY_MEMBER")));

        String auditor = login("auditeur@sji.cm");
        mvc.perform(patch("/api/v1/users/{id}", userId)
                        .header("Authorization", bearer(auditor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "displayName": "Non autorisé",
                                  "studentMatricule": null,
                                  "mfaEnabled": false
                                }
                                """.formatted(updatedEmail)))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/v1/users/{id}", userId).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELETED"));

        mvc.perform(get("/api/v1/users").param("q", updatedEmail).header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/v1/assignments")
                        .param("userId", userId)
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].active").value(false));
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(updatedEmail, password)))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(userToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crossEstablishmentReadIsRefusedAndAudited() throws Exception {
        String token = login("gestionnaire@sji.cm");
        mvc.perform(get("/api/v1/rules").param("establishmentCode", "SJM").header("Authorization", bearer(token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("CROSS_ESTABLISHMENT"));

        String admin = login("admin@delibera.cm");
        mvc.perform(get("/api/v1/audit").param("action", "ACCESS_DENIED").header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
    }

    @Test
    void globalDashboardCanListOnlyTheSelectedEstablishmentsSessions() throws Exception {
        String admin = login("admin@delibera.cm");
        mvc.perform(get("/api/v1/sessions")
                        .param("establishmentCode", "SJM")
                        .header("Authorization", bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].establishment.code").value("SJM"));
    }

    @Test
    void publishedRuleIsImmutableAndSegregationOfDutiesApplies() throws Exception {
        String manager = login("gestionnaire@sji.cm");
        String president = login("president@sji.cm");
        String key = "TST-" + UUID.randomUUID();

        MvcResult creation = mvc.perform(post("/api/v1/rules")
                        .header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "establishmentCode": "SJI",
                                  "key": "%s",
                                  "label": "Règle de test (démonstration)",
                                  "programmeCode": "GI",
                                  "fromLevel": 1,
                                  "toLevel": 2,
                                  "academicYearLabel": "2025-2026",
                                  "justification": "Test d'intégration",
                                  "conditions": [
                                    {"kind": "AVERAGE", "operator": ">=", "value": 10, "sortOrder": 1}
                                  ]
                                }
                                """.formatted(key)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode rule = mapper.readTree(creation.getResponse().getContentAsString());
        String ruleId = rule.get("id").asText();
        String versionId = rule.get("versions").get(0).get("id").asText();

        mvc.perform(post("/api/v1/rules/{ruleId}/versions/{versionId}/submit", ruleId, versionId)
                        .header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motif\":\"Soumission\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"));

        mvc.perform(patch("/api/v1/rules/{ruleId}/versions/{versionId}", ruleId, versionId)
                        .header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"justification\":\"modification interdite\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("RULE_IMMUTABLE"));

        // The manager has RULE_WRITE but no RULE_APPROVE: the permission gate refuses first.
        mvc.perform(post("/api/v1/rules/{ruleId}/versions/{versionId}/approve", ruleId, versionId)
                        .header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motif\":\"auto-approbation\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("FORBIDDEN"));

        mvc.perform(post("/api/v1/rules/{ruleId}/versions/{versionId}/approve", ruleId, versionId)
                        .header("Authorization", bearer(president))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motif\":\"Approbation\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // The administrator owns RULE_WRITE and RULE_APPROVE, so the author check is what refuses.
        String admin = login("admin@delibera.cm");
        String adminKey = "TST-" + UUID.randomUUID();
        MvcResult adminCreation = mvc.perform(post("/api/v1/rules")
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "establishmentCode": "SJI",
                                  "key": "%s",
                                  "label": "Règle auto-approuvée (démonstration)",
                                  "programmeCode": "GI",
                                  "fromLevel": 1,
                                  "toLevel": 2,
                                  "academicYearLabel": "2025-2026",
                                  "justification": "Test de séparation des tâches",
                                  "conditions": [
                                    {"kind": "AVERAGE", "operator": ">=", "value": 10, "sortOrder": 1}
                                  ]
                                }
                                """.formatted(adminKey)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode adminRule = mapper.readTree(adminCreation.getResponse().getContentAsString());
        String adminRuleId = adminRule.get("id").asText();
        String adminVersionId = adminRule.get("versions").get(0).get("id").asText();

        mvc.perform(post("/api/v1/rules/{ruleId}/versions/{versionId}/submit", adminRuleId, adminVersionId)
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motif\":\"Soumission\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/rules/{ruleId}/versions/{versionId}/approve", adminRuleId, adminVersionId)
                        .header("Authorization", bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motif\":\"auto-approbation\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").value("SEGREGATION_OF_DUTIES"));
    }

    @Test
    void importIsControlledThenCommittedAndFrozen() throws Exception {
        String manager = login("gestionnaire@sji.cm");
        String code = "TST-" + UUID.randomUUID().toString().substring(0, 8);
        String csv = "code_ue;libelle_ue;code_filiere;niveau;semestre;credits\n"
                + code + ";UE de test (demonstration);GI;1;S1;4\n";

        MvcResult upload = mvc.perform(multipart("/api/v1/imports")
                        .file(new MockMultipartFile("file", "test.csv", "text/csv",
                                csv.getBytes(StandardCharsets.UTF_8)))
                        .param("establishmentCode", "SJI")
                        .param("dataset", "REFERENTIAL_UE")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.batch.rowsValid").value(1))
                .andReturn();
        JsonNode uploadBody = mapper.readTree(upload.getResponse().getContentAsString());
        String batchId = uploadBody.get("batch").get("id").asText();

        mvc.perform(post("/api/v1/imports/{id}/validate", batchId)
                        .header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VALIDATED"));

        mvc.perform(post("/api/v1/imports/{id}/commit", batchId)
                        .header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMMITTED"))
                .andExpect(jsonPath("$.frozen").value(true))
                .andExpect(jsonPath("$.rowsCreated").value(1));

        mvc.perform(post("/api/v1/imports/{id}/commit", batchId)
                        .header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("IMPORT_FROZEN"));

        mvc.perform(get("/api/v1/ues").param("establishmentCode", "SJI").param("programmeCode", "GI")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.code == '" + code + "')]").exists());
    }

    @Test
    void importWithErrorsCannotBeCommitted() throws Exception {
        String manager = login("gestionnaire@sji.cm");
        String csv = "code_ue;libelle_ue;code_filiere;niveau;semestre;credits\n"
                + "BAD-1;UE invalide (demonstration);INCONNU;1;S1;abc\n";

        MvcResult upload = mvc.perform(multipart("/api/v1/imports")
                        .file(new MockMultipartFile("file", "bad.csv", "text/csv",
                                csv.getBytes(StandardCharsets.UTF_8)))
                        .param("establishmentCode", "SJI")
                        .param("dataset", "REFERENTIAL_UE")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.batch.rowsError").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)))
                .andReturn();
        String batchId = mapper.readTree(upload.getResponse().getContentAsString())
                .get("batch").get("id").asText();

        mvc.perform(post("/api/v1/imports/{id}/validate", batchId)
                        .header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));

        mvc.perform(post("/api/v1/imports/{id}/commit", batchId)
                        .header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict());
    }

    @Test
    void mobileCommandIsIdempotentAndStaleVersionIsQuarantined() throws Exception {
        String manager = login("gestionnaire@sji.cm");
        MvcResult ueResult = mvc.perform(get("/api/v1/ues")
                        .param("establishmentCode", "SJI").param("programmeCode", "GI")
                        .header("Authorization", bearer(manager)))
                .andExpect(status().isOk()).andReturn();
        JsonNode ues = mapper.readTree(ueResult.getResponse().getContentAsString());
        JsonNode ue = ues.get(0);
        String ueId = ue.get("id").asText();
        long version = ue.get("version").asLong();

        String commandId = "cmd-" + UUID.randomUUID();
        String payload = """
                {"clientCommandId":"%s","clientId":"test","deviceId":"test",
                 "entityType":"UE","entityId":"%s","baseVersion":%d,"establishmentCode":"SJI",
                 "payload":{"label":"Libellé synchronisé (démonstration)"}}
                """.formatted(commandId, ueId, version);

        mvc.perform(post("/api/v1/sync/commands").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andExpect(jsonPath("$.replayed").value(false));

        mvc.perform(post("/api/v1/sync/commands").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.replayed").value(true));

        String stale = """
                {"clientCommandId":"%s","clientId":"test","deviceId":"test",
                 "entityType":"UE","entityId":"%s","baseVersion":999999,"establishmentCode":"SJI",
                 "payload":{"label":"Conflit"}}
                """.formatted("cmd-" + UUID.randomUUID(), ueId);

        mvc.perform(post("/api/v1/sync/commands").header("Authorization", bearer(manager))
                        .contentType(MediaType.APPLICATION_JSON).content(stale))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("QUARANTINED"));
    }

    private String login(String email) throws Exception {
        return login(email, "Delibera@2026");
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return mapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }

    private void assertUserScope(String email, String role, String establishment) throws Exception {
        String token = login(email);
        mvc.perform(get("/api/v1/auth/me").header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles").value(org.hamcrest.Matchers.contains(role)))
                .andExpect(jsonPath("$.establishments")
                        .value(org.hamcrest.Matchers.contains(establishment)));
    }

    private void removeDemoAccount(String email) {
        users.findByEmailIgnoreCase(email).ifPresent(user -> {
            assignments.deleteAll(assignments.findByUserIdOrderByCreatedAtDesc(user.getId()));
            assignments.flush();
            users.delete(user);
            users.flush();
        });
    }

    private String bearer(String token) {
        assertThat(token).isNotBlank();
        return "Bearer " + token;
    }
}
