package com.gym.crm.dao.impl;

import com.gym.crm.dao.TrainingDao;
import com.gym.crm.model.Training;
import com.gym.crm.storage.InMemoryStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Repository
public class InMemoryTrainingDao implements TrainingDao {

    private InMemoryStorage storage;

    @Autowired
    public void setStorage(InMemoryStorage storage) {
        this.storage = Objects.requireNonNull(storage, "storage must not be null");
    }

    @Override
    public Training save(Training training) {
        Objects.requireNonNull(training, "training must not be null");
        Training saved = storage.saveTraining(training);
        log.debug("Saved training id={}", saved.getId());
        return saved;
    }

    @Override
    public Optional<Training> findById(Long id) {
        Optional<Training> result = storage.findTrainingById(id);
        log.debug("Lookup training id={}, found={}", id, result.isPresent());
        return result;
    }

    @Override
    public List<Training> findAll() {
        List<Training> trainings = storage.findAllTrainings();
        log.debug("Retrieved {} trainings", trainings.size());
        return trainings;
    }
}