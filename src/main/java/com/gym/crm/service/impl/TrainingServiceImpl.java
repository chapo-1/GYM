package com.gym.crm.service.impl;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.dao.TrainerDao;
import com.gym.crm.dao.TrainingDao;
import com.gym.crm.dao.TrainingTypeDao;
import com.gym.crm.dao.UserDao;
import com.gym.crm.exception.AccessDeniedException;
import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.service.TrainingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class TrainingServiceImpl implements TrainingService {

    private TrainingDao trainingDao;
    private TraineeDao traineeDao;
    private TrainerDao trainerDao;
    private TrainingTypeDao trainingTypeDao;
    private UserDao userDao;

    @Autowired
    public void setTrainingDao(TrainingDao trainingDao) {
        this.trainingDao = Objects.requireNonNull(trainingDao, "trainingDao must not be null");
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = Objects.requireNonNull(traineeDao, "traineeDao must not be null");
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = Objects.requireNonNull(trainerDao, "trainerDao must not be null");
    }

    @Autowired
    public void setTrainingTypeDao(TrainingTypeDao trainingTypeDao) {
        this.trainingTypeDao = Objects.requireNonNull(trainingTypeDao, "trainingTypeDao must not be null");
    }

    @Autowired
    public void setUserDao(UserDao userDao) {
        this.userDao = Objects.requireNonNull(userDao, "userDao must not be null");
    }

    @Override
    @Transactional
    public Training addTraining(String authenticatedUsername,
                                String authenticatedPassword,
                                String traineeUsername,
                                String trainerUsername,
                                String trainingName,
                                String trainingTypeName,
                                LocalDate trainingDate,
                                Integer trainingDuration) {
        authenticateUser(authenticatedUsername, authenticatedPassword);
        validateTrainingInputs(traineeUsername, trainerUsername, trainingName, trainingDate, trainingDuration);
        if (trainingTypeName == null || trainingTypeName.isBlank()) {
            throw new IllegalArgumentException("Training type name must not be blank");
        }

        String normalizedTraineeUsername = traineeUsername.trim();
        String normalizedTrainerUsername = trainerUsername.trim();
        String normalizedTypeName = trainingTypeName.trim();

        Trainee trainee = loadTrainee(normalizedTraineeUsername);
        Trainer trainer = loadTrainer(normalizedTrainerUsername);
        TrainingType trainingType = trainingTypeDao.findByName(normalizedTypeName)
                .orElseThrow(() -> {
                    log.warn("Cannot create training; trainingType='{}' not found", normalizedTypeName);
                    return new EntityNotFoundException("TrainingType not found: " + normalizedTypeName);
                });

        return persistTraining(trainee, trainer, trainingName.trim(), trainingType, trainingDate, trainingDuration);
    }

    @Override
    @Transactional
    public Training addTraining(String authenticatedUsername,
                                String authenticatedPassword,
                                String traineeUsername,
                                String trainerUsername,
                                String trainingName,
                                LocalDate trainingDate,
                                Integer trainingDuration) {
        authenticateUser(authenticatedUsername, authenticatedPassword);
        validateTrainingInputs(traineeUsername, trainerUsername, trainingName, trainingDate, trainingDuration);

        Trainee trainee = loadTrainee(traineeUsername.trim());
        Trainer trainer = loadTrainer(trainerUsername.trim());
        TrainingType trainingType = trainer.getSpecialization();

        return persistTraining(trainee, trainer, trainingName.trim(), trainingType, trainingDate, trainingDuration);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTraineeTrainings(String traineeUsername,
                                              String password,
                                              LocalDate fromDate,
                                              LocalDate toDate,
                                              String trainerName,
                                              String trainingTypeName) {
        String normalizedUsername = authenticateTrainee(traineeUsername, password);
        validateDateRange(fromDate, toDate);

        List<Training> trainings = trainingDao.findByTraineeUsernameAndCriteria(
                normalizedUsername, fromDate, toDate, trainerName, trainingTypeName);
        log.debug("Retrieved {} trainings for trainee='{}'", trainings.size(), normalizedUsername);
        return trainings;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTrainerTrainings(String trainerUsername,
                                              String password,
                                              LocalDate fromDate,
                                              LocalDate toDate,
                                              String traineeName) {
        String normalizedUsername = authenticateTrainer(trainerUsername, password);
        validateDateRange(fromDate, toDate);

        List<Training> trainings = trainingDao.findByTrainerUsernameAndCriteria(
                normalizedUsername, fromDate, toDate, traineeName);
        log.debug("Retrieved {} trainings for trainer='{}'", trainings.size(), normalizedUsername);
        return trainings;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainingType> getAllTrainingTypes(String authenticatedUsername, String authenticatedPassword) {
        authenticateUser(authenticatedUsername, authenticatedPassword);
        List<TrainingType> types = trainingTypeDao.findAll();
        log.debug("Retrieved {} training types", types.size());
        return types;
    }

    private Trainee loadTrainee(String username) {
        return traineeDao.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Cannot create training; trainee='{}' not found", username);
                    return new EntityNotFoundException("Trainee not found: " + username);
                });
    }

    private Trainer loadTrainer(String username) {
        return trainerDao.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("Cannot create training; trainer='{}' not found", username);
                    return new EntityNotFoundException("Trainer not found: " + username);
                });
    }

    private Training persistTraining(Trainee trainee,
                                     Trainer trainer,
                                     String trainingName,
                                     TrainingType trainingType,
                                     LocalDate trainingDate,
                                     Integer trainingDuration) {
        Training training = new Training(
                trainee,
                trainer,
                trainingName,
                trainingType,
                trainingDate,
                trainingDuration
        );
        Training saved = trainingDao.save(training);
        log.info("Created training id={}, name='{}', trainee='{}', trainer='{}', date={}, duration={}",
                saved.getId(), saved.getTrainingName(), trainee.getUser().getUsername(),
                trainer.getUser().getUsername(), trainingDate, trainingDuration);
        return saved;
    }

    private void authenticateUser(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            log.warn("User authentication failed: missing credentials");
            throw new AuthenticationException("Invalid user credentials");
        }
        String normalizedUsername = username.trim();
        User user = userDao.findByUsername(normalizedUsername)
                .orElseThrow(() -> {
                    log.warn("User authentication failed for username='{}'", normalizedUsername);
                    return new AuthenticationException("Invalid user credentials");
                });
        if (!Objects.equals(user.getPassword(), password)) {
            log.warn("User authentication failed for username='{}'", normalizedUsername);
            throw new AuthenticationException("Invalid user credentials");
        }
    }

    private String authenticateTrainee(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            log.warn("Trainee authentication failed: missing credentials");
            throw new AuthenticationException("Invalid trainee credentials");
        }
        String normalizedUsername = username.trim();
        Trainee trainee = traineeDao.findByUsername(normalizedUsername).orElse(null);
        if (trainee == null) {
            if (hasValidUserCredentials(normalizedUsername, password)) {
                log.warn("Access denied for username='{}': user does not have a trainee profile", normalizedUsername);
                throw new AccessDeniedException("User does not have a trainee profile: " + normalizedUsername);
            }
            log.warn("Trainee authentication failed for username='{}'", normalizedUsername);
            throw new AuthenticationException("Invalid trainee credentials");
        }
        if (!Objects.equals(trainee.getUser().getPassword(), password)) {
            log.warn("Trainee authentication failed for username='{}'", normalizedUsername);
            throw new AuthenticationException("Invalid trainee credentials");
        }
        return normalizedUsername;
    }

    private String authenticateTrainer(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            log.warn("Trainer authentication failed: missing credentials");
            throw new AuthenticationException("Invalid trainer credentials");
        }
        String normalizedUsername = username.trim();
        Trainer trainer = trainerDao.findByUsername(normalizedUsername).orElse(null);
        if (trainer == null) {
            if (hasValidUserCredentials(normalizedUsername, password)) {
                log.warn("Access denied for username='{}': user does not have a trainer profile", normalizedUsername);
                throw new AccessDeniedException("User does not have a trainer profile: " + normalizedUsername);
            }
            log.warn("Trainer authentication failed for username='{}'", normalizedUsername);
            throw new AuthenticationException("Invalid trainer credentials");
        }
        if (!Objects.equals(trainer.getUser().getPassword(), password)) {
            log.warn("Trainer authentication failed for username='{}'", normalizedUsername);
            throw new AuthenticationException("Invalid trainer credentials");
        }
        return normalizedUsername;
    }

    private boolean hasValidUserCredentials(String normalizedUsername, String password) {
        return userDao.findByUsername(normalizedUsername)
                .map(user -> Objects.equals(user.getPassword(), password))
                .orElse(false);
    }

    private void validateTrainingInputs(String traineeUsername,
                                        String trainerUsername,
                                        String trainingName,
                                        LocalDate trainingDate,
                                        Integer trainingDuration) {
        if (traineeUsername == null || traineeUsername.isBlank()) {
            throw new IllegalArgumentException("Trainee username must not be blank");
        }
        if (trainerUsername == null || trainerUsername.isBlank()) {
            throw new IllegalArgumentException("Trainer username must not be blank");
        }
        if (trainingName == null || trainingName.isBlank()) {
            throw new IllegalArgumentException("Training name must not be blank");
        }
        if (trainingDate == null) {
            throw new IllegalArgumentException("Training date must not be null");
        }
        if (trainingDuration == null || trainingDuration <= 0) {
            throw new IllegalArgumentException("Training duration must be positive");
        }
    }

    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("fromDate must not be after toDate");
        }
    }
}