package com.gym.crm.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Slf4j
public class StorageDataReader {

    private final ObjectMapper objectMapper;

    public StorageDataReader() {
        this(createDefaultObjectMapper());
    }

    public StorageDataReader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    private static ObjectMapper createDefaultObjectMapper() {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper;
    }

    public InitialStorageData read(Resource resource) {
        if (resource == null || !resource.exists()) {
            String description = resource == null ? "null" : resource.getDescription();
            log.error("Initialization resource does not exist: {}", description);
            throw new StorageInitializationException("Initialization resource does not exist: " + description);
        }

        log.info("Reading initial storage data from {}", resource.getDescription());
        try (InputStream inputStream = resource.getInputStream()) {
            InitialStorageData data = objectMapper.readValue(inputStream, InitialStorageData.class);
            if (data == null) {
                throw new StorageInitializationException("Initialization file is empty: " + resource.getDescription());
            }
            validate(data);
            log.debug("Parsed and validated seed data: {} trainees, {} trainers, {} trainings",
                    data.trainees().size(), data.trainers().size(), data.trainings().size());
            return data;
        } catch (StorageInitializationException e) {
            log.error("Invalid initialization data in {}: {}", resource.getDescription(), e.getMessage());
            throw e;
        } catch (IOException e) {
            log.error("Failed to read or parse initialization file {}", resource.getDescription(), e);
            throw new StorageInitializationException(
                    "Failed to parse initialization file: " + resource.getDescription(), e);
        }
    }

    private void validate(InitialStorageData data) {
        Set<Long> traineeIds = new HashSet<>();
        Set<Long> trainerIds = new HashSet<>();
        Set<Long> trainingIds = new HashSet<>();
        Set<String> usernames = new HashSet<>();

        for (Trainee trainee : data.trainees()) {
            if (trainee == null || trainee.getId() == null) {
                throw new StorageInitializationException("Malformed trainee record: missing trainee or id");
            }
            if (!traineeIds.add(trainee.getId())) {
                throw new StorageInitializationException("Duplicate trainee id in seed data: " + trainee.getId());
            }
            validateUser(trainee.getUser(), "trainee id=" + trainee.getId(), usernames);
        }

        for (Trainer trainer : data.trainers()) {
            if (trainer == null || trainer.getId() == null) {
                throw new StorageInitializationException("Malformed trainer record: missing trainer or id");
            }
            if (!trainerIds.add(trainer.getId())) {
                throw new StorageInitializationException("Duplicate trainer id in seed data: " + trainer.getId());
            }
            validateUser(trainer.getUser(), "trainer id=" + trainer.getId(), usernames);
            validateTrainingType(trainer.getSpecialization(), "trainer id=" + trainer.getId());
        }

        for (Training training : data.trainings()) {
            if (training == null || training.getId() == null) {
                throw new StorageInitializationException("Malformed training record: missing training or id");
            }
            if (!trainingIds.add(training.getId())) {
                throw new StorageInitializationException("Duplicate training id in seed data: " + training.getId());
            }
            if (training.getTraineeId() == null || !traineeIds.contains(training.getTraineeId())) {
                throw new StorageInitializationException(
                        "Training id=" + training.getId() + " references unknown traineeId=" + training.getTraineeId());
            }
            if (training.getTrainerId() == null || !trainerIds.contains(training.getTrainerId())) {
                throw new StorageInitializationException(
                        "Training id=" + training.getId() + " references unknown trainerId=" + training.getTrainerId());
            }
            if (isBlank(training.getTrainingName())) {
                throw new StorageInitializationException("Training id=" + training.getId() + " has blank trainingName");
            }
            validateTrainingType(training.getTrainingType(), "training id=" + training.getId());
            if (training.getTrainingDate() == null) {
                throw new StorageInitializationException("Training id=" + training.getId() + " has null trainingDate");
            }
            if (training.getTrainingDuration() == null || training.getTrainingDuration() <= 0) {
                throw new StorageInitializationException(
                        "Training id=" + training.getId() + " must have positive trainingDuration");
            }
        }
    }

    private void validateUser(User user, String context, Set<String> usernames) {
        if (user == null) {
            throw new StorageInitializationException("Missing user for " + context);
        }
        if (isBlank(user.getFirstName()) || isBlank(user.getLastName())
                || isBlank(user.getUsername()) || isBlank(user.getPassword())) {
            throw new StorageInitializationException("Malformed user fields for " + context);
        }
        String normalizedUsername = user.getUsername().toLowerCase(Locale.ROOT);
        if (!usernames.add(normalizedUsername)) {
            throw new StorageInitializationException(
                    "Duplicate username in seed data: " + user.getUsername());
        }
    }

    private void validateTrainingType(TrainingType type, String context) {
        if (type == null || isBlank(type.getTrainingTypeName())) {
            throw new StorageInitializationException("Missing or blank trainingType for " + context);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}