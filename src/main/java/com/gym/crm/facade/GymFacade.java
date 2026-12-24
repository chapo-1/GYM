package com.gym.crm.facade;

import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.service.TraineeService;
import com.gym.crm.service.TrainerService;
import com.gym.crm.service.TrainingService;
import com.gym.crm.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Slf4j
@Component
public class GymFacade {

    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;
    private final UserService userService;

    @Autowired
    public GymFacade(TraineeService traineeService,
                     TrainerService trainerService,
                     TrainingService trainingService,
                     UserService userService) {
        this.traineeService = Objects.requireNonNull(traineeService, "traineeService must not be null");
        this.trainerService = Objects.requireNonNull(trainerService, "trainerService must not be null");
        this.trainingService = Objects.requireNonNull(trainingService, "trainingService must not be null");
        this.userService = Objects.requireNonNull(userService, "userService must not be null");
    }

    // --- User operations ---

    public boolean authenticateUser(String username, String password) {
        log.debug("Facade: authenticateUser username='{}'", username);
        return userService.authenticate(username, password);
    }

    public void changeUserPassword(String username, String oldPassword, String newPassword) {
        log.debug("Facade: changeUserPassword username='{}'", username);
        userService.changePassword(username, oldPassword, newPassword);
    }

    public User setUserActiveStatus(String username, String password, boolean targetActive) {
        log.debug("Facade: setUserActiveStatus username='{}', targetActive={}", username, targetActive);
        return userService.setActiveStatus(username, password, targetActive);
    }

    // --- Trainee operations ---

    public Trainee createTrainee(Trainee trainee) {
        log.debug("Facade: createTrainee");
        return traineeService.create(trainee);
    }

    public boolean authenticateTrainee(String username, String password) {
        log.debug("Facade: authenticateTrainee username='{}'", username);
        return traineeService.authenticate(username, password);
    }

    public Trainee getTraineeByUsername(String username, String password) {
        log.debug("Facade: getTraineeByUsername username='{}'", username);
        return traineeService.findByUsername(username, password);
    }

    public void changeTraineePassword(String username, String oldPassword, String newPassword) {
        log.debug("Facade: changeTraineePassword username='{}'", username);
        traineeService.changePassword(username, oldPassword, newPassword);
    }

    public Trainee updateTrainee(String username, String password, Trainee updatedTrainee) {
        log.debug("Facade: updateTrainee username='{}'", username);
        return traineeService.update(username, password, updatedTrainee);
    }

    public Trainee activateTrainee(String username, String password) {
        log.debug("Facade: activateTrainee username='{}'", username);
        return traineeService.activate(username, password);
    }

    public Trainee deactivateTrainee(String username, String password) {
        log.debug("Facade: deactivateTrainee username='{}'", username);
        return traineeService.deactivate(username, password);
    }

    public void deleteTraineeByUsername(String username, String password) {
        log.debug("Facade: deleteTraineeByUsername username='{}'", username);
        traineeService.deleteByUsername(username, password);
    }

    public List<Trainer> getUnassignedActiveTrainers(String traineeUsername, String password) {
        log.debug("Facade: getUnassignedActiveTrainers traineeUsername='{}'", traineeUsername);
        return traineeService.getUnassignedActiveTrainers(traineeUsername, password);
    }

    public Trainee updateTraineeTrainersList(String traineeUsername,
                                             String password,
                                             Collection<String> trainerUsernames) {
        log.debug("Facade: updateTraineeTrainersList traineeUsername='{}'", traineeUsername);
        return traineeService.updateTrainersList(traineeUsername, password, trainerUsernames);
    }

    // --- Trainer operations ---

    public Trainer createTrainer(Trainer trainer) {
        log.debug("Facade: createTrainer");
        return trainerService.create(trainer);
    }

    public boolean authenticateTrainer(String username, String password) {
        log.debug("Facade: authenticateTrainer username='{}'", username);
        return trainerService.authenticate(username, password);
    }

    public Trainer getTrainerByUsername(String username, String password) {
        log.debug("Facade: getTrainerByUsername username='{}'", username);
        return trainerService.findByUsername(username, password);
    }

    public void changeTrainerPassword(String username, String oldPassword, String newPassword) {
        log.debug("Facade: changeTrainerPassword username='{}'", username);
        trainerService.changePassword(username, oldPassword, newPassword);
    }

    public Trainer updateTrainer(String username, String password, Trainer updatedTrainer) {
        log.debug("Facade: updateTrainer username='{}'", username);
        return trainerService.update(username, password, updatedTrainer);
    }

    public Trainer activateTrainer(String username, String password) {
        log.debug("Facade: activateTrainer username='{}'", username);
        return trainerService.activate(username, password);
    }

    public Trainer deactivateTrainer(String username, String password) {
        log.debug("Facade: deactivateTrainer username='{}'", username);
        return trainerService.deactivate(username, password);
    }

    // --- Training operations ---

    public Training addTraining(String authenticatedUsername,
                                String authenticatedPassword,
                                String traineeUsername,
                                String trainerUsername,
                                String trainingName,
                                String trainingTypeName,
                                LocalDate trainingDate,
                                Integer trainingDuration) {
        log.debug("Facade: addTraining trainee='{}', trainer='{}', type='{}'",
                traineeUsername, trainerUsername, trainingTypeName);
        return trainingService.addTraining(
                authenticatedUsername,
                authenticatedPassword,
                traineeUsername,
                trainerUsername,
                trainingName,
                trainingTypeName,
                trainingDate,
                trainingDuration
        );
    }

    public Training addTraining(String authenticatedUsername,
                                String authenticatedPassword,
                                String traineeUsername,
                                String trainerUsername,
                                String trainingName,
                                LocalDate trainingDate,
                                Integer trainingDuration) {
        log.debug("Facade: addTraining trainee='{}', trainer='{}'", traineeUsername, trainerUsername);
        return trainingService.addTraining(
                authenticatedUsername,
                authenticatedPassword,
                traineeUsername,
                trainerUsername,
                trainingName,
                trainingDate,
                trainingDuration
        );
    }

    public List<Training> getTraineeTrainings(String traineeUsername,
                                              String password,
                                              LocalDate fromDate,
                                              LocalDate toDate,
                                              String trainerName,
                                              String trainingTypeName) {
        log.debug("Facade: getTraineeTrainings traineeUsername='{}'", traineeUsername);
        return trainingService.getTraineeTrainings(
                traineeUsername, password, fromDate, toDate, trainerName, trainingTypeName);
    }

    public List<Training> getTrainerTrainings(String trainerUsername,
                                              String password,
                                              LocalDate fromDate,
                                              LocalDate toDate,
                                              String traineeName) {
        log.debug("Facade: getTrainerTrainings trainerUsername='{}'", trainerUsername);
        return trainingService.getTrainerTrainings(
                trainerUsername, password, fromDate, toDate, traineeName);
    }

    public List<TrainingType> getAllTrainingTypes(String authenticatedUsername, String authenticatedPassword) {
        log.debug("Facade: getAllTrainingTypes");
        return trainingService.getAllTrainingTypes(authenticatedUsername, authenticatedPassword);
    }
}