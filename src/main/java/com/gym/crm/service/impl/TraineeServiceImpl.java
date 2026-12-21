package com.gym.crm.service.impl;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.dao.TrainerDao;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.User;
import com.gym.crm.service.TraineeService;
import com.gym.crm.util.CredentialsGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Service
public class TraineeServiceImpl implements TraineeService {

    private TraineeDao traineeDao;
    private TrainerDao trainerDao;
    private CredentialsGenerator credentialsGenerator;

    @Autowired
    public void setTraineeDao(TraineeDao traineeDao) {
        this.traineeDao = Objects.requireNonNull(traineeDao, "traineeDao must not be null");
    }

    @Autowired
    public void setTrainerDao(TrainerDao trainerDao) {
        this.trainerDao = Objects.requireNonNull(trainerDao, "trainerDao must not be null");
    }

    @Autowired
    public void setCredentialsGenerator(CredentialsGenerator credentialsGenerator) {
        this.credentialsGenerator = Objects.requireNonNull(
                credentialsGenerator, "credentialsGenerator must not be null");
    }

    @Override
    public Trainee create(Trainee trainee) {
        validateTraineeUser(trainee);

        Trainee toCreate = new Trainee(trainee);
        User user = toCreate.getUser();
        user.setFirstName(user.getFirstName().trim());
        user.setLastName(user.getLastName().trim());
        user.setUsername(credentialsGenerator.generateUsername(
                user.getFirstName(), user.getLastName(), this::usernameExists));
        user.setPassword(credentialsGenerator.generatePassword());
        user.setActive(true);

        Trainee saved = traineeDao.save(toCreate);
        log.info("Created trainee profile id={}, username={}", saved.getId(), saved.getUser().getUsername());
        return saved;
    }

    @Override
    public Trainee update(Trainee trainee) {
        validateTraineeUser(trainee);
        if (trainee.getId() == null) {
            throw new IllegalArgumentException("Trainee id must not be null for update");
        }

        Trainee existing = traineeDao.findById(trainee.getId())
                .orElseThrow(() -> {
                    log.warn("Cannot update trainee; id={} not found", trainee.getId());
                    return new EntityNotFoundException("Trainee not found with id=" + trainee.getId());
                });

        Trainee toUpdate = getToUpdate(trainee, existing);

        Trainee updated = traineeDao.update(toUpdate)
                .orElseThrow(() -> new EntityNotFoundException("Trainee not found with id=" + trainee.getId()));
        log.info("Updated trainee profile id={}, username={}", updated.getId(), updated.getUser().getUsername());
        return updated;
    }

    private Trainee getToUpdate(Trainee trainee, Trainee existing) {
        User existingUser = existing.getUser();
        User incomingUser = trainee.getUser();

        User updatedUser = new User(existingUser);
        updatedUser.setFirstName(incomingUser.getFirstName().trim());
        updatedUser.setLastName(incomingUser.getLastName().trim());
        updatedUser.setActive(incomingUser.isActive());

        return new Trainee(
                existing.getId(),
                trainee.getDateOfBirth(),
                trainee.getAddress(),
                updatedUser
        );
    }

    @Override
    public void deleteById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Trainee id must not be null");
        }
        boolean deleted = traineeDao.deleteById(id);
        if (!deleted) {
            log.warn("Cannot delete trainee; id={} not found", id);
            throw new EntityNotFoundException("Trainee not found with id=" + id);
        }
        log.info("Deleted trainee profile id={}", id);
    }

    @Override
    public Optional<Trainee> findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Trainee id must not be null");
        }
        log.debug("Selecting trainee by id={}", id);
        return traineeDao.findById(id);
    }

    @Override
    public Optional<Trainee> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username must not be blank");
        }
        log.debug("Selecting trainee by username={}", username.trim());
        return traineeDao.findByUsername(username.trim());
    }

    @Override
    public List<Trainee> findAll() {
        log.debug("Selecting all trainees");
        return traineeDao.findAll();
    }

    private boolean usernameExists(String username) {
        return traineeDao.existsByUsername(username) || trainerDao.existsByUsername(username);
    }

    private void validateTraineeUser(Trainee trainee) {
        if (trainee == null || trainee.getUser() == null) {
            throw new IllegalArgumentException("Trainee and user must not be null");
        }
        User user = trainee.getUser();
        if (user.getFirstName() == null || user.getFirstName().isBlank()) {
            throw new IllegalArgumentException("Trainee first name must not be blank");
        }
        if (user.getLastName() == null || user.getLastName().isBlank()) {
            throw new IllegalArgumentException("Trainee last name must not be blank");
        }
    }
}