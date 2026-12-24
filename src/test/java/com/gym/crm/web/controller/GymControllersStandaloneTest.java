package com.gym.crm.web.controller;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.facade.GymFacade;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.web.auth.AuthenticatedUser;
import com.gym.crm.web.error.GlobalExceptionHandler;
import com.gym.crm.web.logging.TransactionIdFilter;
import com.gym.crm.web.mapper.GymDtoMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class GymControllersStandaloneTest {

    @Mock
    private GymFacade gymFacade;

    private MockMvc mockMvc;

    private final AuthenticatedUser john = new AuthenticatedUser("John.Doe", "secret1234");
    private final AuthenticatedUser alex = new AuthenticatedUser("Alex.Taylor", "trainerPass");

    @BeforeEach
    void setUp() {
        GymDtoMapper mapper = new GymDtoMapper();
        ObjectMapper objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new UserController(gymFacade),
                        new TraineeController(gymFacade, mapper),
                        new TrainerController(gymFacade, mapper),
                        new TrainingController(gymFacade, mapper)
                )
                .setControllerAdvice(new GlobalExceptionHandler())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(objectMapper))
                .addFilters(new TransactionIdFilter())
                .build();
    }

    @Test
    void traineeRegistrationReturns201LocationAndTransactionId() throws Exception {
        User user = new User("John", "Doe", "John.Doe", "GenPass123", true);
        Trainee saved = new Trainee(LocalDate.of(1998, 5, 10), "Tbilisi", user);
        when(gymFacade.createTrainee(any(Trainee.class))).thenReturn(saved);

        mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "John",
                                  "lastName": "Doe",
                                  "dateOfBirth": "1998-05-10",
                                  "address": "Tbilisi"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/trainees/John.Doe")))
                .andExpect(header().exists(TransactionIdFilter.TRANSACTION_ID_HEADER))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.username").value("John.Doe"))
                .andExpect(jsonPath("$.password").value("GenPass123"));
    }

    @Test
    void validationFailuresReturn400ProblemDetailsWithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "   ",
                                  "lastName": "",
                                  "dateOfBirth": "2099-01-01"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.type").value(endsWith("/validation-error")))
                .andExpect(jsonPath("$.transactionId").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.firstName").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.lastName").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.dateOfBirth").isNotEmpty());
    }

    @Test
    void malformedJsonAndUnknownPropertiesReturn400() throws Exception {
        mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.APPLICATION_JSON)
                        // language=TEXT
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(endsWith("/malformed-request")));

        mockMvc.perform(put("/api/v1/trainers/Alex.Taylor")
                        .requestAttr(AuthenticatedUser.REQUEST_ATTRIBUTE, alex)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Alex",
                                  "lastName": "Taylor",
                                  "isActive": true,
                                  "specialization": "yoga"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(endsWith("/malformed-request")));
    }

    @Test
    void invalidQueryDateFormatReturns400() throws Exception {
        mockMvc.perform(get("/api/v1/trainees/John.Doe/trainings")
                        .param("periodFrom", "not-a-date")
                        .requestAttr(AuthenticatedUser.REQUEST_ATTRIBUTE, john))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(endsWith("/invalid-parameter")));
    }

    @Test
    void loginRejectsInvalidCredentialsWith401AndWwwAuthenticate() throws Exception {
        when(gymFacade.authenticateUser("John.Doe", "badPass")).thenReturn(false);

        mockMvc.perform(post("/api/v1/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "John.Doe",
                                  "password": "badPass"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("Basic")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(endsWith("/authentication-failed")));
    }

    @Test
    void ownershipChecksReturn403WhenActingOnAnotherUser() throws Exception {
        mockMvc.perform(get("/api/v1/trainees/Other.User")
                        .requestAttr(AuthenticatedUser.REQUEST_ATTRIBUTE, john))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value(endsWith("/access-denied")));

        mockMvc.perform(post("/api/v1/trainings")
                        .requestAttr(AuthenticatedUser.REQUEST_ATTRIBUTE, john)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "traineeUsername": "Other.Trainee",
                                  "trainerUsername": "Alex.Taylor",
                                  "trainingName": "Yoga Session",
                                  "trainingDate": "2026-06-01",
                                  "trainingDuration": 60
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value(endsWith("/access-denied")));

        verifyNoInteractions(gymFacade);
    }

    @Test
    void mapsNotFoundConflictMethodNotAllowedUnsupportedMediaAnd500Safely() throws Exception {
        when(gymFacade.createTrainer(any(Trainer.class)))
                .thenThrow(new EntityNotFoundException("TrainingType not found: boxing"));
        mockMvc.perform(post("/api/v1/trainers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Alex","lastName":"Taylor","specialization":"boxing"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value(endsWith("/not-found")));

        when(gymFacade.setUserActiveStatus("John.Doe", "secret1234", true))
                .thenThrow(new IllegalStateException("User is already active: John.Doe"));
        mockMvc.perform(patch("/api/v1/users/John.Doe/status")
                        .requestAttr(AuthenticatedUser.REQUEST_ATTRIBUTE, john)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"isActive": true}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value(endsWith("/state-conflict")));

        when(gymFacade.updateTrainee(eq("John.Doe"), eq("secret1234"), any(Trainee.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key constraint"));
        mockMvc.perform(put("/api/v1/trainees/John.Doe")
                        .requestAttr(AuthenticatedUser.REQUEST_ATTRIBUTE, john)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"John","lastName":"Doe","isActive":true}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value(endsWith("/data-conflict")));

        mockMvc.perform(delete("/api/v1/training-types")
                        .requestAttr(AuthenticatedUser.REQUEST_ATTRIBUTE, john))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.type").value(endsWith("/method-not-allowed")));

        mockMvc.perform(post("/api/v1/trainees")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("plain text"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.type").value(endsWith("/unsupported-media-type")));

        when(gymFacade.getAllTrainingTypes("John.Doe", "secret1234"))
                .thenThrow(new RuntimeException("SELECT * FROM sensitive_sql_error"));
        mockMvc.perform(get("/api/v1/training-types")
                        .requestAttr(AuthenticatedUser.REQUEST_ATTRIBUTE, john))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.type").value(endsWith("/internal-error")))
                .andExpect(jsonPath("$.detail").value("An unexpected internal error occurred"))
                .andExpect(content().string(not(containsString("sensitive_sql_error"))));
    }

    @Test
    void trainingTypesAndAddTrainingValidationWorkAsExpected() throws Exception {
        when(gymFacade.getAllTrainingTypes("John.Doe", "secret1234"))
                .thenReturn(List.of(new TrainingType(1L, "fitness"), new TrainingType(2L, "yoga")));

        mockMvc.perform(get("/api/v1/training-types")
                        .requestAttr(AuthenticatedUser.REQUEST_ATTRIBUTE, john))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].trainingType").value("fitness"));

        mockMvc.perform(post("/api/v1/trainings")
                        .requestAttr(AuthenticatedUser.REQUEST_ATTRIBUTE, john)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "traineeUsername": "John.Doe",
                                  "trainerUsername": "Alex.Taylor",
                                  "trainingName": "Morning HIIT",
                                  "trainingDate": "2026-06-01",
                                  "trainingDuration": -10
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.trainingDuration").isNotEmpty());

        when(gymFacade.getTraineeByUsername("John.Doe", "secret1234"))
                .thenThrow(new AuthenticationException("Invalid trainee credentials"));
        mockMvc.perform(get("/api/v1/trainees/John.Doe")
                        .requestAttr(AuthenticatedUser.REQUEST_ATTRIBUTE, john))
                .andExpect(status().isUnauthorized());
    }
}