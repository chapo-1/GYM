package com.gym.crm.facade;

import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.service.TraineeService;
import com.gym.crm.service.TrainerService;
import com.gym.crm.service.TrainingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Component
public class GymFacade {

    private final TraineeService traineeService;
    private final TrainerService trainerService;
    private final TrainingService trainingService;

    @Autowired
    public GymFacade(TraineeService traineeService,
                     TrainerService trainerService,
                     TrainingService trainingService) {
        this.traineeService = Objects.requireNonNull(traineeService, "traineeService must not be null");
        this.trainerService = Objects.requireNonNull(trainerService, "trainerService must not be null");
        this.trainingService = Objects.requireNonNull(trainingService, "trainingService must not be null");
    }

    // --- Trainee operations ---

    public Trainee createTrainee(Trainee trainee) {
        log.debug("Facade: createTrainee");
        return traineeService.create(trainee);
    }

    public Trainee updateTrainee(Trainee trainee) {
        log.debug("Facade: updateTrainee");
        return traineeService.update(trainee);
    }

    public void deleteTrainee(Long id) {
        log.debug("Facade: deleteTrainee id={}", id);
        traineeService.deleteById(id);
    }

    public Optional<Trainee> getTraineeById(Long id) {
        log.debug("Facade: getTraineeById id={}", id);
        return traineeService.findById(id);
    }

    public Optional<Trainee> getTraineeByUsername(String username) {
        log.debug("Facade: getTraineeByUsername username={}", username);
        return traineeService.findByUsername(username);
    }

    public List<Trainee> getAllTrainees() {
        log.debug("Facade: getAllTrainees");
        return traineeService.findAll();
    }

    // --- Trainer operations ---

    public Trainer createTrainer(Trainer trainer) {
        log.debug("Facade: createTrainer");
        return trainerService.create(trainer);
    }

    public Trainer updateTrainer(Trainer trainer) {
        log.debug("Facade: updateTrainer");
        return trainerService.update(trainer);
    }

    public Optional<Trainer> getTrainerById(Long id) {
        log.debug("Facade: getTrainerById id={}", id);
        return trainerService.findById(id);
    }

    public Optional<Trainer> getTrainerByUsername(String username) {
        log.debug("Facade: getTrainerByUsername username={}", username);
        return trainerService.findByUsername(username);
    }

    public List<Trainer> getAllTrainers() {
        log.debug("Facade: getAllTrainers");
        return trainerService.findAll();
    }

    // --- Training operations ---

    public Training createTraining(Training training) {
        log.debug("Facade: createTraining");
        return trainingService.create(training);
    }

    public Optional<Training> getTrainingById(Long id) {
        log.debug("Facade: getTrainingById id={}", id);
        return trainingService.findById(id);
    }

    public List<Training> getAllTrainings() {
        log.debug("Facade: getAllTrainings");
        return trainingService.findAll();
    }
}