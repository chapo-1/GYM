package com.gym.crm.service.impl;

import com.gym.crm.dao.TrainerDao;
import com.gym.crm.dao.TrainingTypeDao;
import com.gym.crm.dao.UserDao;
import com.gym.crm.exception.AccessDeniedException;
import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.service.TrainerService;
import com.gym.crm.util.CredentialsGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Slf4j
@Service
public class TrainerServiceImpl implements TrainerService {

    private TrainerDao trainerDao;
    private TrainingTypeDao trainingTypeDao;
    private UserDao userDao;
    private CredentialsGenerator credentialsGenerator;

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

    @Autowired
    public void setCredentialsGenerator(CredentialsGenerator credentialsGenerator) {
        this.credentialsGenerator = Objects.requireNonNull(
                credentialsGenerator, "credentialsGenerator must not be null");
    }

    @Override
    @Transactional
    public Trainer create(Trainer trainer) {
        validateRequiredUserNames(trainer);
        TrainingType specialization = resolveSpecialization(trainer.getSpecialization());

        String firstName = trainer.getUser().getFirstName().trim();
        String lastName = trainer.getUser().getLastName().trim();
        String username = credentialsGenerator.generateUsername(firstName, lastName, userDao::existsByUsername);
        String password = credentialsGenerator.generatePassword();

        User user = new User(firstName, lastName, username, password, Boolean.TRUE);
        Trainer toCreate = new Trainer(specialization, user);

        Trainer saved = trainerDao.save(toCreate);
        log.info("Created trainer profile id={}, username='{}', specialization='{}'",
                saved.getId(), saved.getUser().getUsername(), specialization.getTrainingTypeName());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            log.debug("Trainer authentication rejected due to blank credentials");
            return false;
        }
        String normalizedUsername = username.trim();
        boolean matched = trainerDao.findByUsername(normalizedUsername)
                .map(trainer -> Objects.equals(trainer.getUser().getPassword(), password))
                .orElse(false);
        log.debug("Trainer authentication result for username='{}': {}", normalizedUsername, matched);
        return matched;
    }

    @Override
    @Transactional(readOnly = true)
    public Trainer findByUsername(String username, String password) {
        Trainer trainer = authenticateAndLoadTrainer(username, password);
        log.debug("Selected trainer profile username='{}'", trainer.getUser().getUsername());
        return trainer;
    }

    @Override
    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        Trainer trainer = authenticateAndLoadTrainer(username, oldPassword);
        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("New password must not be blank");
        }
        if (Objects.equals(oldPassword, newPassword)) {
            throw new IllegalArgumentException("New password must differ from current password");
        }

        trainer.getUser().setPassword(newPassword);
        trainerDao.update(trainer);
        log.info("Changed password for trainer username='{}'", trainer.getUser().getUsername());
    }

    @Override
    @Transactional
    public Trainer update(String username, String password, Trainer updatedTrainer) {
        Trainer existing = authenticateAndLoadTrainer(username, password);
        validateUpdateFields(updatedTrainer);

        User incomingUser = updatedTrainer.getUser();
        User existingUser = existing.getUser();
        existingUser.setFirstName(incomingUser.getFirstName().trim());
        existingUser.setLastName(incomingUser.getLastName().trim());
        existingUser.setActive(incomingUser.getActive());

        Trainer saved = trainerDao.update(existing)
                .orElseThrow(() -> new EntityNotFoundException("Trainer not found: " + existingUser.getUsername()));
        log.info("Updated trainer profile id={}, username='{}'", saved.getId(), saved.getUser().getUsername());
        return saved;
    }

    @Override
    @Transactional
    public Trainer activate(String username, String password) {
        return changeActiveStatus(username, password, true);
    }

    @Override
    @Transactional
    public Trainer deactivate(String username, String password) {
        return changeActiveStatus(username, password, false);
    }

    private Trainer changeActiveStatus(String username, String password, boolean targetActive) {
        Trainer trainer = authenticateAndLoadTrainer(username, password);
        User user = trainer.getUser();
        if (Boolean.valueOf(targetActive).equals(user.getActive())) {
            String state = targetActive ? "active" : "inactive";
            log.warn("Rejected non-idempotent status change; trainer='{}' is already {}", user.getUsername(), state);
            throw new IllegalStateException("Trainer profile is already " + state + ": " + user.getUsername());
        }

        user.setActive(targetActive);
        Trainer saved = trainerDao.update(trainer)
                .orElseThrow(() -> new EntityNotFoundException("Trainer not found: " + user.getUsername()));
        log.info("Changed trainer username='{}' active status to {}", user.getUsername(), targetActive);
        return saved;
    }

    private Trainer authenticateAndLoadTrainer(String username, String password) {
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
        return trainer;
    }

    private boolean hasValidUserCredentials(String normalizedUsername, String password) {
        return userDao.findByUsername(normalizedUsername)
                .map(user -> Objects.equals(user.getPassword(), password))
                .orElse(false);
    }

    private TrainingType resolveSpecialization(TrainingType specialization) {
        if (specialization == null) {
            throw new IllegalArgumentException("Trainer specialization must not be null");
        }
        if (specialization.getId() != null) {
            return trainingTypeDao.findById(specialization.getId())
                    .orElseThrow(() -> {
                        log.warn("Unknown training type id={}", specialization.getId());
                        return new EntityNotFoundException("TrainingType not found with id=" + specialization.getId());
                    });
        }
        if (specialization.getTrainingTypeName() == null || specialization.getTrainingTypeName().isBlank()) {
            throw new IllegalArgumentException("Trainer specialization id or name must be provided");
        }
        String typeName = specialization.getTrainingTypeName().trim();
        return trainingTypeDao.findByName(typeName)
                .orElseThrow(() -> {
                    log.warn("Unknown training type name='{}'", typeName);
                    return new EntityNotFoundException("TrainingType not found: " + typeName);
                });
    }

    private void validateRequiredUserNames(Trainer trainer) {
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

    private void validateUpdateFields(Trainer trainer) {
        validateRequiredUserNames(trainer);
        if (trainer.getUser().getActive() == null) {
            throw new IllegalArgumentException("Trainer active flag must not be null");
        }
    }
}