package com.gym.crm.dao.impl;

import com.gym.crm.dao.TrainerDao;
import com.gym.crm.model.Trainer;
import com.gym.crm.storage.InMemoryStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Repository
public class InMemoryTrainerDao implements TrainerDao {

    private InMemoryStorage storage;

    @Autowired
    public void setStorage(InMemoryStorage storage) {
        this.storage = Objects.requireNonNull(storage, "storage must not be null");
    }

    @Override
    public Trainer save(Trainer trainer) {
        Objects.requireNonNull(trainer, "trainer must not be null");
        Trainer saved = storage.saveTrainer(trainer);
        log.debug("Saved trainer id={}", saved.getId());
        return saved;
    }

    @Override
    public Optional<Trainer> update(Trainer trainer) {
        Objects.requireNonNull(trainer, "trainer must not be null");
        Optional<Trainer> updated = storage.updateTrainer(trainer);
        log.debug("Updated trainer id={}, found={}", trainer.getId(), updated.isPresent());
        return updated;
    }

    @Override
    public Optional<Trainer> findById(Long id) {
        Optional<Trainer> result = storage.findTrainerById(id);
        log.debug("Lookup trainer id={}, found={}", id, result.isPresent());
        return result;
    }

    @Override
    public Optional<Trainer> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        Optional<Trainer> result = storage.findAllTrainers().stream()
                .filter(trainer -> trainer.getUser() != null
                        && username.equalsIgnoreCase(trainer.getUser().getUsername()))
                .findFirst();
        log.debug("Lookup trainer username={}, found={}", username, result.isPresent());
        return result;
    }

    @Override
    public List<Trainer> findAll() {
        List<Trainer> trainers = storage.findAllTrainers();
        log.debug("Retrieved {} trainers", trainers.size());
        return trainers;
    }

    @Override
    public boolean existsByUsername(String username) {
        return findByUsername(username).isPresent();
    }
}