package com.gym.crm.dao.impl;

import com.gym.crm.dao.TrainerDao;
import com.gym.crm.model.Trainer;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@Slf4j
public class JpaTrainerDao implements TrainerDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Trainer save(Trainer trainer) {
        entityManager.persist(trainer);
        String username = trainer.getUser() != null ? trainer.getUser().getUsername() : null;
        log.info("Persisted trainer id={}, username='{}'", trainer.getId(), username);
        return trainer;
    }

    @Override
    public Optional<Trainer> update(Trainer trainer) {
        if (trainer == null || trainer.getId() == null) {
            log.debug("Skipping trainer update because trainer or id is null");
            return Optional.empty();
        }
        if (entityManager.find(Trainer.class, trainer.getId()) == null) {
            log.debug("Trainer not found for update, id={}", trainer.getId());
            return Optional.empty();
        }
        Trainer merged = entityManager.merge(trainer);
        String username = merged.getUser() != null ? merged.getUser().getUsername() : null;
        log.info("Updated trainer id={}, username='{}'", merged.getId(), username);
        return Optional.of(merged);
    }

    @Override
    public Optional<Trainer> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        log.debug("Finding trainer by id={}", id);
        return Optional.ofNullable(entityManager.find(Trainer.class, id));
    }

    @Override
    public Optional<Trainer> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        log.debug("Finding trainer profile by username='{}'", username);
        return entityManager.createQuery(
                        "SELECT DISTINCT tr FROM Trainer tr " +
                                "JOIN FETCH tr.user u " +
                                "JOIN FETCH tr.specialization " +
                                "LEFT JOIN FETCH tr.trainees tn " +
                                "LEFT JOIN FETCH tn.user " +
                                "WHERE u.username = :username",
                        Trainer.class
                )
                .setParameter("username", username)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    public List<Trainer> findByUsernames(Collection<String> usernames) {
        if (usernames == null || usernames.isEmpty()) {
            return List.of();
        }
        log.debug("Finding trainers by {} usernames", usernames.size());
        return entityManager.createQuery(
                        "SELECT tr FROM Trainer tr " +
                                "JOIN FETCH tr.user u " +
                                "JOIN FETCH tr.specialization " +
                                "WHERE u.username IN :usernames",
                        Trainer.class
                )
                .setParameter("usernames", usernames)
                .getResultList();
    }

    @Override
    public List<Trainer> findUnassignedActiveByTraineeUsername(String traineeUsername) {
        if (traineeUsername == null || traineeUsername.isBlank()) {
            return List.of();
        }
        log.debug("Finding unassigned active trainers for trainee='{}'", traineeUsername);
        return entityManager.createQuery(
                        "SELECT tr FROM Trainer tr " +
                                "JOIN FETCH tr.user u " +
                                "JOIN FETCH tr.specialization " +
                                "WHERE u.active = true " +
                                "AND NOT EXISTS (" +
                                "    SELECT 1 FROM Trainee t " +
                                "    JOIN t.trainers assigned " +
                                "    WHERE t.user.username = :traineeUsername " +
                                "    AND assigned = tr" +
                                ") " +
                                "ORDER BY u.username ASC",
                        Trainer.class
                )
                .setParameter("traineeUsername", traineeUsername)
                .getResultList();
    }

    @Override
    public List<Trainer> findAll() {
        log.debug("Finding all trainers");
        return entityManager.createQuery(
                        "SELECT tr FROM Trainer tr " +
                                "JOIN FETCH tr.user " +
                                "JOIN FETCH tr.specialization " +
                                "ORDER BY tr.id ASC",
                        Trainer.class
                )
                .getResultList();
    }

    @Override
    public boolean existsByUsername(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }
        log.debug("Checking if trainer exists for username='{}'", username);
        Long count = entityManager.createQuery(
                        "SELECT COUNT(tr.id) FROM Trainer tr JOIN tr.user u WHERE u.username = :username",
                        Long.class
                )
                .setParameter("username", username)
                .getSingleResult();
        return count != null && count > 0;
    }
}