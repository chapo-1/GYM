package com.gym.crm.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gym.crm.support.PostgresIntegrationTestBase;
import com.gym.crm.web.config.WebConfig;
import com.gym.crm.web.logging.TransactionIdFilter;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GymRestApiIntegrationTest extends PostgresIntegrationTestBase {

    private static AnnotationConfigWebApplicationContext webContext;
    private static MockMvc mockMvc;
    private static ObjectMapper objectMapper;

    @BeforeAll
    static void initWebContext() {
        webContext = new AnnotationConfigWebApplicationContext();
        webContext.setParent(CONTEXT);
        webContext.setServletContext(new MockServletContext());
        webContext.register(WebConfig.class);
        webContext.refresh();

        objectMapper = webContext.getBean(ObjectMapper.class);
        mockMvc = MockMvcBuilders.webAppContextSetup(webContext)
                .addFilters(new TransactionIdFilter())
                .build();
    }

    @AfterAll
    static void closeWebContext() {
        if (webContext != null) {
            webContext.close();
        }
    }

    @Test
    void fullEndToEndRestLifecycleAcrossAllEndpoints() throws Exception {
        Credentials trainee = registerTrainee("John", "Doe", "1998-05-10", "Tbilisi");
        Credentials trainer1 = registerTrainer("Alex", "Taylor", "yoga");
        Credentials trainer2 = registerTrainer("Maya", "Lin", "fitness");

        assertEquals("John.Doe", trainee.username());
        assertEquals(10, trainee.password().length());
        assertEquals("Alex.Taylor", trainer1.username());

        mockMvc.perform(post("/api/v1/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"%s"}
                                """.formatted(trainee.username(), trainee.password())))
                .andExpect(status().isOk())
                .andExpect(header().exists(TransactionIdFilter.TRANSACTION_ID_HEADER));

        mockMvc.perform(post("/api/v1/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","password":"wrongPassword"}
                                """.formatted(trainee.username())))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/api/v1/training-types"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, containsString("Basic")));

        String newTraineePassword = "NewSecure99!";
        mockMvc.perform(put("/api/v1/users/password")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","oldPassword":"%s","newPassword":"%s"}
                                """.formatted(trainee.username(), trainee.password(), newTraineePassword)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/trainees/" + trainee.username())
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password())))
                .andExpect(status().isUnauthorized());

        trainee = new Credentials(trainee.username(), newTraineePassword);

        mockMvc.perform(get("/api/v1/trainees/" + trainee.username())
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.dateOfBirth").value("1998-05-10"))
                .andExpect(jsonPath("$.address").value("Tbilisi"))
                .andExpect(jsonPath("$.isActive").value(true))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.trainers", hasSize(0)));

        mockMvc.perform(put("/api/v1/trainees/" + trainee.username())
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Johnny",
                                  "lastName": "Doe",
                                  "dateOfBirth": "1998-05-10",
                                  "address": "Batumi",
                                  "isActive": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("John.Doe"))
                .andExpect(jsonPath("$.firstName").value("Johnny"))
                .andExpect(jsonPath("$.address").value("Batumi"));

        mockMvc.perform(get("/api/v1/trainers/" + trainer1.username())
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainer1.username(), trainer1.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Alex"))
                .andExpect(jsonPath("$.specialization").value("yoga"))
                .andExpect(jsonPath("$.isActive").value(true));

        mockMvc.perform(put("/api/v1/trainers/" + trainer1.username())
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainer1.username(), trainer1.password()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Alexander","lastName":"Taylor","isActive":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Alex.Taylor"))
                .andExpect(jsonPath("$.firstName").value("Alexander"))
                .andExpect(jsonPath("$.specialization").value("yoga"));

        mockMvc.perform(get("/api/v1/trainees/" + trainee.username() + "/unassigned-trainers")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].username").value("Alex.Taylor"))
                .andExpect(jsonPath("$[1].username").value("Maya.Lin"));

        String assignBody = """
                {"trainerUsernames":["Alex.Taylor"]}
                """;
        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(put("/api/v1/trainees/" + trainee.username() + "/trainers")
                            .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password()))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(assignBody))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].username").value("Alex.Taylor"))
                    .andExpect(jsonPath("$[0].specialization").value("yoga"));
        }

        mockMvc.perform(get("/api/v1/trainees/" + trainee.username() + "/unassigned-trainers")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].username").value("Maya.Lin"));

        mockMvc.perform(get("/api/v1/training-types")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))))
                .andExpect(jsonPath("$[*].trainingType", hasItems("yoga", "fitness")));

        mockMvc.perform(post("/api/v1/trainings")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "traineeUsername": "John.Doe",
                                  "trainerUsername": "Alex.Taylor",
                                  "trainingName": "Morning Yoga",
                                  "trainingDate": "2026-06-10",
                                  "trainingDuration": 60
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/trainings")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainer2.username(), trainer2.password()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "traineeUsername": "John.Doe",
                                  "trainerUsername": "Maya.Lin",
                                  "trainingName": "Evening HIIT",
                                  "trainingDate": "2026-07-15",
                                  "trainingDuration": 45
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/trainees/" + trainee.username() + "/trainings")
                        .param("periodFrom", "2026-06-01")
                        .param("periodTo", "2026-06-30")
                        .param("trainerName", "alex")
                        .param("trainingType", "yoga")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].trainingName").value("Morning Yoga"))
                .andExpect(jsonPath("$[0].trainingType").value("yoga"))
                .andExpect(jsonPath("$[0].trainerName").value("Alexander Taylor"))
                .andExpect(jsonPath("$[0].trainingDuration").value(60));

        mockMvc.perform(get("/api/v1/trainees/" + trainee.username() + "/trainings")
                        .param("trainerName", "NonExistent")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/v1/trainees/" + trainee.username() + "/trainings")
                        .param("periodFrom", "2026-08-01")
                        .param("periodTo", "2026-07-01")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password())))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/api/v1/trainers/" + trainer1.username() + "/trainings")
                        .param("traineeName", "johnny")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainer1.username(), trainer1.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].trainingName").value("Morning Yoga"))
                .andExpect(jsonPath("$[0].traineeName").value("Johnny Doe"));

        mockMvc.perform(patch("/api/v1/users/" + trainee.username() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isActive": true}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/v1/users/" + trainee.username() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isActive": false}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/users/" + trainee.username() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isActive": false}
                                """))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/v1/users/" + trainee.username() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isActive": true}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/users/" + trainer2.username() + "/status")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainer2.username(), trainer2.password()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isActive": false}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/trainees/" + trainee.username())
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password())))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/trainees/" + trainee.username())
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainee.username(), trainee.password())))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/trainers/" + trainer1.username() + "/trainings")
                        .header(HttpHeaders.AUTHORIZATION, basicAuth(trainer1.username(), trainer1.password())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private Credentials registerTrainee(String firstName, String lastName, String dob, String address) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "%s",
                                  "lastName": "%s",
                                  "dateOfBirth": "%s",
                                  "address": "%s"
                                }
                                """.formatted(firstName, lastName, dob, address)))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(header().exists(TransactionIdFilter.TRANSACTION_ID_HEADER))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return new Credentials(json.get("username").asText(), json.get("password").asText());
    }

    private Credentials registerTrainer(String firstName, String lastName, String specialization) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/trainers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "%s",
                                  "lastName": "%s",
                                  "specialization": "%s"
                                }
                                """.formatted(firstName, lastName, specialization)))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return new Credentials(json.get("username").asText(), json.get("password").asText());
    }

    private String basicAuth(String username, String password) {
        String token = Base64.getEncoder()
                .encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
        return "Basic " + token;
    }

    private record Credentials(String username, String password) {
    }
}