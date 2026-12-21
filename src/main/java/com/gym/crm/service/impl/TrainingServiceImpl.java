package com.gym.crm.service.impl;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.dao.TrainerDao;
import com.gym.crm.dao.TrainingDao;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Training;
import com.gym.crm.service.TrainingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
public class TrainingServiceImpl implements TrainingService {

    private TrainingDao trainingDao;
    private TraineeDao traineeDao;
    private TrainerDao trainerDao;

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

    @Override
    public Training create(Training training) {
        validateTraining(training);

        if (traineeDao.findById(training.getTraineeId()).isEmpty()) {
            log.warn("Cannot create training; traineeId={} not found", training.getTraineeId());
            throw new EntityNotFoundException("Trainee not found with id=" + training.getTraineeId());
        }
        if (trainerDao.findById(training.getTrainerId()).isEmpty()) {
            log.warn("Cannot create training; trainerId={} not found", training.getTrainerId());
            throw new EntityNotFoundException("Trainer not found with id=" + training.getTrainerId());
        }

        Training toCreate = new Training(training);
        toCreate.setTrainingName(toCreate.getTrainingName().trim());

        Training saved = trainingDao.save(toCreate);
        log.info("Created training id={}, name='{}', traineeId={}, trainerId={}",
                saved.getId(), saved.getTrainingName(), saved.getTraineeId(), saved.getTrainerId());
        return saved;
    }

    @Override
    public Optional<Training> findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Training id must not be null");
        }
        log.debug("Selecting training by id={}", id);
        return trainingDao.findById(id);
    }

    @Override
    public List<Training> findAll() {
        log.debug("Selecting all trainings");
        return trainingDao.findAll();
    }

    private void validateTraining(Training training) {
        if (training == null) {
            throw new IllegalArgumentException("Training must not be null");
        }
        if (training.getTraineeId() == null) {
            throw new IllegalArgumentException("Trainee id must not be null");
        }
        if (training.getTrainerId() == null) {
            throw new IllegalArgumentException("Trainer id must not be null");
        }
        if (training.getTrainingName() == null || training.getTrainingName().isBlank()) {
            throw new IllegalArgumentException("Training name must not be blank");
        }
        if (training.getTrainingType() == null
                || training.getTrainingType().getTrainingTypeName() == null
                || training.getTrainingType().getTrainingTypeName().isBlank()) {
            throw new IllegalArgumentException("Training type must not be blank");
        }
        if (training.getTrainingDate() == null) {
            throw new IllegalArgumentException("Training date must not be null");
        }
        if (training.getTrainingDuration() == null || training.getTrainingDuration() <= 0) {
            throw new IllegalArgumentException("Training duration must be positive");
        }
    }
}