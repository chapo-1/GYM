package com.gym.crm.service.impl;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.dao.TrainerDao;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.service.TrainerService;
import com.gym.crm.util.CredentialsGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
public class TrainerServiceImpl implements TrainerService {

    private TrainerDao trainerDao;
    private TraineeDao traineeDao;
    private CredentialsGenerator credentialsGenerator;

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = Objects.requireNonNull(trainerDao, "trainerDao must not be null");
    }

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = Objects.requireNonNull(traineeDao, "traineeDao must not be null");
    }

    @Autowired
    public void setCredentialsGenerator(CredentialsGenerator credentialsGenerator) {
        this.credentialsGenerator = Objects.requireNonNull(
                credentialsGenerator, "credentialsGenerator must not be null");
    }

    @Override
    public Trainer create(Trainer trainer) {
        validateTrainerUser(trainer);
        validateSpecialization(trainer.getSpecialization());

        Trainer toCreate = new Trainer(trainer);
        User user = toCreate.getUser();
        user.setFirstName(user.getFirstName().trim());
        user.setLastName(user.getLastName().trim());
        user.setUsername(credentialsGenerator.generateUsername(
                user.getFirstName(), user.getLastName(), this::usernameExists));
        user.setPassword(credentialsGenerator.generatePassword());
        user.setActive(true);

        Trainer saved = trainerDao.save(toCreate);
        log.info("Created trainer profile id={}, username={}", saved.getId(), saved.getUser().getUsername());
        return saved;
    }

    @Override
    public Trainer update(Trainer trainer) {
        validateTrainerUser(trainer);
        if (trainer.getId() == null) {
            throw new IllegalArgumentException("Trainer id must not be null for update");
        }

        Trainer existing = trainerDao.findById(trainer.getId())
                .orElseThrow(() -> {
                    log.warn("Cannot update trainer; id={} not found", trainer.getId());
                    return new EntityNotFoundException("Trainer not found with id=" + trainer.getId());
                });

        TrainingType specialization = trainer.getSpecialization() != null
                ? validatedSpecializationCopy(trainer.getSpecialization())
                : new TrainingType(existing.getSpecialization());

        Trainer toUpdate = buildUpdatedTrainer(existing, trainer, specialization);

        Trainer updated = trainerDao.update(toUpdate)
                .orElseThrow(() -> new EntityNotFoundException("Trainer not found with id=" + trainer.getId()));
        log.info("Updated trainer profile id={}, username={}", updated.getId(), updated.getUser().getUsername());
        return updated;
    }

    private Trainer buildUpdatedTrainer(Trainer existing, Trainer incoming, TrainingType specialization) {
        User incomingUser = incoming.getUser();
        User updatedUser = new User(existing.getUser());
        updatedUser.setFirstName(incomingUser.getFirstName().trim());
        updatedUser.setLastName(incomingUser.getLastName().trim());
        updatedUser.setActive(incomingUser.isActive());

        return new Trainer(existing.getId(), specialization, updatedUser);
    }

    @Override
    public Optional<Trainer> findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Trainer id must not be null");
        }
        log.debug("Selecting trainer by id={}", id);
        return trainerDao.findById(id);
    }

    @Override
    public Optional<Trainer> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username must not be blank");
        }
        log.debug("Selecting trainer by username={}", username.trim());
        return trainerDao.findByUsername(username.trim());
    }

    @Override
    public List<Trainer> findAll() {
        log.debug("Selecting all trainers");
        return trainerDao.findAll();
    }

    private boolean usernameExists(String username) {
        return traineeDao.existsByUsername(username) || trainerDao.existsByUsername(username);
    }

    private void validateTrainerUser(Trainer trainer) {
        if (trainer == null || trainer.getUser() == null) {
            throw new IllegalArgumentException("Trainer and user must not be null");
        }
        User user = trainer.getUser();
        if (user.getFirstName() == null || user.getFirstName().isBlank()) {
            throw new IllegalArgumentException("Trainer first name must not be blank");
        }
        if (user.getLastName() == null || user.getLastName().isBlank()) {
            throw new IllegalArgumentException("Trainer last name must not be blank");
        }
    }

    private void validateSpecialization(TrainingType specialization) {
        if (specialization == null
                || specialization.getTrainingTypeName() == null
                || specialization.getTrainingTypeName().isBlank()) {
            throw new IllegalArgumentException("Trainer specialization must not be blank");
        }
    }

    private TrainingType validatedSpecializationCopy(TrainingType specialization) {
        validateSpecialization(specialization);
        return new TrainingType(specialization);
    }
}