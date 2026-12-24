package com.gym.crm.service.impl;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.dao.TrainerDao;
import com.gym.crm.dao.UserDao;
import com.gym.crm.exception.AccessDeniedException;
import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.User;
import com.gym.crm.service.TraineeService;
import com.gym.crm.util.CredentialsGenerator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TraineeServiceImpl implements TraineeService {

    private TraineeDao traineeDao;
    private TrainerDao trainerDao;
    private UserDao userDao;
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
    public Trainee create(Trainee trainee) {
        validateRequiredUserNames(trainee);

        String firstName = trainee.getUser().getFirstName().trim();
        String lastName = trainee.getUser().getLastName().trim();
        String username = credentialsGenerator.generateUsername(firstName, lastName, userDao::existsByUsername);
        String password = credentialsGenerator.generatePassword();

        User user = new User(firstName, lastName, username, password, Boolean.TRUE);
        Trainee toCreate = new Trainee(trainee.getDateOfBirth(), normalizeOptionalText(trainee.getAddress()), user);

        Trainee saved = traineeDao.save(toCreate);
        log.info("Created trainee profile id={}, username='{}'", saved.getId(), saved.getUser().getUsername());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            log.debug("Trainee authentication rejected due to blank credentials");
            return false;
        }
        String normalizedUsername = username.trim();
        boolean matched = traineeDao.findByUsername(normalizedUsername)
                .map(trainee -> Objects.equals(trainee.getUser().getPassword(), password))
                .orElse(false);
        log.debug("Trainee authentication result for username='{}': {}", normalizedUsername, matched);
        return matched;
    }

    @Override
    @Transactional(readOnly = true)
    public Trainee findByUsername(String username, String password) {
        Trainee trainee = authenticateAndLoadTrainee(username, password);
        log.debug("Selected trainee profile username='{}'", trainee.getUser().getUsername());
        return trainee;
    }

    @Override
    @Transactional
    public void changePassword(String username, String oldPassword, String newPassword) {
        Trainee trainee = authenticateAndLoadTrainee(username, oldPassword);
        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("New password must not be blank");
        }
        if (Objects.equals(oldPassword, newPassword)) {
            throw new IllegalArgumentException("New password must differ from current password");
        }

        trainee.getUser().setPassword(newPassword);
        traineeDao.update(trainee);
        log.info("Changed password for trainee username='{}'", trainee.getUser().getUsername());
    }

    @Override
    @Transactional
    public Trainee update(String username, String password, Trainee updatedTrainee) {
        Trainee existing = authenticateAndLoadTrainee(username, password);
        validateUpdateFields(updatedTrainee);

        User incomingUser = updatedTrainee.getUser();
        User existingUser = existing.getUser();
        existingUser.setFirstName(incomingUser.getFirstName().trim());
        existingUser.setLastName(incomingUser.getLastName().trim());
        existingUser.setActive(incomingUser.getActive());

        existing.setDateOfBirth(updatedTrainee.getDateOfBirth());
        existing.setAddress(normalizeOptionalText(updatedTrainee.getAddress()));

        Trainee saved = traineeDao.update(existing)
                .orElseThrow(() -> new EntityNotFoundException("Trainee not found: " + existingUser.getUsername()));
        log.info("Updated trainee profile id={}, username='{}'", saved.getId(), saved.getUser().getUsername());
        return saved;
    }

    @Override
    @Transactional
    public Trainee activate(String username, String password) {
        return changeActiveStatus(username, password, true);
    }

    @Override
    @Transactional
    public Trainee deactivate(String username, String password) {
        return changeActiveStatus(username, password, false);
    }

    @Override
    @Transactional
    public void deleteByUsername(String username, String password) {
        Trainee trainee = authenticateAndLoadTrainee(username, password);
        String targetUsername = trainee.getUser().getUsername();
        boolean deleted = traineeDao.deleteByUsername(targetUsername);
        if (!deleted) {
            log.warn("Trainee disappeared before deletion for username='{}'", targetUsername);
            throw new EntityNotFoundException("Trainee not found: " + targetUsername);
        }
        log.info("Deleted trainee profile username='{}'", targetUsername);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Trainer> getUnassignedActiveTrainers(String username, String password) {
        Trainee trainee = authenticateAndLoadTrainee(username, password);
        String targetUsername = trainee.getUser().getUsername();
        List<Trainer> trainers = trainerDao.findUnassignedActiveByTraineeUsername(targetUsername);
        log.debug("Found {} unassigned active trainers for trainee='{}'", trainers.size(), targetUsername);
        return trainers;
    }

    @Override
    @Transactional
    public Trainee updateTrainersList(String username, String password, Collection<String> trainerUsernames) {
        Trainee trainee = authenticateAndLoadTrainee(username, password);
        if (trainerUsernames == null) {
            throw new IllegalArgumentException("Trainer usernames list must not be null");
        }

        Set<String> normalizedUsernames = new LinkedHashSet<>();
        for (String trainerUsername : trainerUsernames) {
            if (trainerUsername == null || trainerUsername.isBlank()) {
                throw new IllegalArgumentException("Trainer username in list must not be blank");
            }
            normalizedUsernames.add(trainerUsername.trim());
        }

        List<Trainer> resolvedTrainers = List.of();
        if (!normalizedUsernames.isEmpty()) {
            List<Trainer> foundTrainers = trainerDao.findByUsernames(normalizedUsernames);
            Map<String, Trainer> trainersByUsername = foundTrainers.stream()
                    .collect(Collectors.toMap(t -> t.getUser().getUsername(), Function.identity()));

            List<String> missing = normalizedUsernames.stream()
                    .filter(name -> !trainersByUsername.containsKey(name))
                    .toList();
            if (!missing.isEmpty()) {
                log.warn("Cannot update trainers for trainee='{}'; unknown trainer usernames={}",
                        trainee.getUser().getUsername(), missing);
                throw new EntityNotFoundException("Trainers not found: " + missing);
            }

            List<String> inactive = foundTrainers.stream()
                    .filter(t -> !Boolean.TRUE.equals(t.getUser().getActive()))
                    .map(t -> t.getUser().getUsername())
                    .toList();
            if (!inactive.isEmpty()) {
                log.warn("Cannot assign inactive trainers {} to trainee='{}'",
                        inactive, trainee.getUser().getUsername());
                throw new IllegalArgumentException("Cannot assign inactive trainers: " + inactive);
            }

            resolvedTrainers = normalizedUsernames.stream()
                    .map(trainersByUsername::get)
                    .toList();
        }

        trainee.clearTrainers();
        for (Trainer trainer : resolvedTrainers) {
            trainee.addTrainer(trainer);
        }

        Trainee saved = traineeDao.update(trainee)
                .orElseThrow(() -> new EntityNotFoundException("Trainee not found: " + trainee.getUser().getUsername()));
        log.info("Updated trainers list for trainee='{}', assignedCount={}",
                saved.getUser().getUsername(), saved.getTrainers().size());
        return saved;
    }

    private Trainee changeActiveStatus(String username, String password, boolean targetActive) {
        Trainee trainee = authenticateAndLoadTrainee(username, password);
        User user = trainee.getUser();
        if (Boolean.valueOf(targetActive).equals(user.getActive())) {
            String state = targetActive ? "active" : "inactive";
            log.warn("Rejected non-idempotent status change; trainee='{}' is already {}", user.getUsername(), state);
            throw new IllegalStateException("Trainee profile is already " + state + ": " + user.getUsername());
        }

        user.setActive(targetActive);
        Trainee saved = traineeDao.update(trainee)
                .orElseThrow(() -> new EntityNotFoundException("Trainee not found: " + user.getUsername()));
        log.info("Changed trainee username='{}' active status to {}", user.getUsername(), targetActive);
        return saved;
    }

    private Trainee authenticateAndLoadTrainee(String username, String password) {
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
        return trainee;
    }

    private boolean hasValidUserCredentials(String normalizedUsername, String password) {
        return userDao.findByUsername(normalizedUsername)
                .map(user -> Objects.equals(user.getPassword(), password))
                .orElse(false);
    }

    private void validateRequiredUserNames(Trainee trainee) {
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

    private void validateUpdateFields(Trainee trainee) {
        validateRequiredUserNames(trainee);
        if (trainee.getUser().getActive() == null) {
            throw new IllegalArgumentException("Trainee active flag must not be null");
        }
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}