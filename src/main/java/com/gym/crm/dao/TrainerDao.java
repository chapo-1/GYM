package com.gym.crm.dao;

import com.gym.crm.model.Trainer;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TrainerDao {
    Trainer save(Trainer trainer);

    Optional<Trainer> update(Trainer trainer);

    Optional<Trainer> findById(Long id);

    Optional<Trainer> findByUsername(String username);

    List<Trainer> findByUsernames(Collection<String> usernames);

    List<Trainer> findUnassignedActiveByTraineeUsername(String traineeUsername);

    List<Trainer> findAll();

    boolean existsByUsername(String username);
}