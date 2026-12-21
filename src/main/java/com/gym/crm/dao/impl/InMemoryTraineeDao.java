package com.gym.crm.dao.impl;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.model.Trainee;
import com.gym.crm.storage.InMemoryStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Repository
public class InMemoryTraineeDao implements TraineeDao {

    private InMemoryStorage storage;

    @Autowired
    public void setStorage(InMemoryStorage storage) {
        this.storage = Objects.requireNonNull(storage, "storage must not be null");
    }

    @Override
    public Trainee save(Trainee trainee) {
        Objects.requireNonNull(trainee, "trainee must not be null");
        Trainee saved = storage.saveTrainee(trainee);
        log.debug("Saved trainee id={}", saved.getId());
        return saved;
    }

    @Override
    public Optional<Trainee> update(Trainee trainee) {
        Objects.requireNonNull(trainee, "trainee must not be null");
        Optional<Trainee> updated = storage.updateTrainee(trainee);
        log.debug("Updated trainee id={}, found={}", trainee.getId(), updated.isPresent());
        return updated;
    }

    @Override
    public boolean deleteById(Long id) {
        boolean deleted = storage.deleteTraineeById(id);
        log.debug("Deleted trainee id={}, result={}", id, deleted);
        return deleted;
    }

    @Override
    public Optional<Trainee> findById(Long id) {
        Optional<Trainee> result = storage.findTraineeById(id);
        log.debug("Lookup trainee id={}, found={}", id, result.isPresent());
        return result;
    }

    @Override
    public Optional<Trainee> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        Optional<Trainee> result = storage.findAllTrainees().stream()
                .filter(trainee -> trainee.getUser() != null
                        && username.equalsIgnoreCase(trainee.getUser().getUsername()))
                .findFirst();
        log.debug("Lookup trainee username={}, found={}", username, result.isPresent());
        return result;
    }

    @Override
    public List<Trainee> findAll() {
        List<Trainee> trainees = storage.findAllTrainees();
        log.debug("Retrieved {} trainees", trainees.size());
        return trainees;
    }

    @Override
    public boolean existsByUsername(String username) {
        return findByUsername(username).isPresent();
    }
}