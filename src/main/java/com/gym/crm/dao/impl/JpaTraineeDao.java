package com.gym.crm.dao.impl;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.model.Trainee;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@Slf4j
public class JpaTraineeDao implements TraineeDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Trainee save(Trainee trainee) {
        entityManager.persist(trainee);
        String username = trainee.getUser() != null ? trainee.getUser().getUsername() : null;
        log.info("Persisted trainee id={}, username='{}'", trainee.getId(), username);
        return trainee;
    }

    @Override
    public Optional<Trainee> update(Trainee trainee) {
        if (trainee == null || trainee.getId() == null) {
            log.debug("Skipping trainee update because trainee or id is null");
            return Optional.empty();
        }
        if (entityManager.find(Trainee.class, trainee.getId()) == null) {
            log.debug("Trainee not found for update, id={}", trainee.getId());
            return Optional.empty();
        }
        Trainee merged = entityManager.merge(trainee);
        String username = merged.getUser() != null ? merged.getUser().getUsername() : null;
        log.info("Updated trainee id={}, username='{}'", merged.getId(), username);
        return Optional.of(merged);
    }

    @Override
    public boolean deleteByUsername(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }
        Optional<Trainee> existing = entityManager.createQuery(
                        "SELECT t FROM Trainee t JOIN t.user u WHERE u.username = :username",
                        Trainee.class
                )
                .setParameter("username", username)
                .getResultList()
                .stream()
                .findFirst();

        if (existing.isEmpty()) {
            log.debug("Trainee not found for deletion, username='{}'", username);
            return false;
        }

        Trainee trainee = existing.get();
        entityManager.remove(trainee);
        log.info("Deleted trainee id={}, username='{}'", trainee.getId(), username);
        return true;
    }

    @Override
    public Optional<Trainee> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        log.debug("Finding trainee by id={}", id);
        return Optional.ofNullable(entityManager.find(Trainee.class, id));
    }

    @Override
    public Optional<Trainee> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        log.debug("Finding trainee profile by username='{}'", username);
        return entityManager.createQuery(
                        "SELECT DISTINCT t FROM Trainee t " +
                                "JOIN FETCH t.user u " +
                                "LEFT JOIN FETCH t.trainers tr " +
                                "LEFT JOIN FETCH tr.user " +
                                "LEFT JOIN FETCH tr.specialization " +
                                "WHERE u.username = :username",
                        Trainee.class
                )
                .setParameter("username", username)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    public List<Trainee> findAll() {
        log.debug("Finding all trainees");
        return entityManager.createQuery(
                        "SELECT t FROM Trainee t JOIN FETCH t.user ORDER BY t.id ASC",
                        Trainee.class
                )
                .getResultList();
    }

    @Override
    public boolean existsByUsername(String username) {
        if (username == null || username.isBlank()) {
            return false;
        }
        log.debug("Checking if trainee exists for username='{}'", username);
        Long count = entityManager.createQuery(
                        "SELECT COUNT(t.id) FROM Trainee t JOIN t.user u WHERE u.username = :username",
                        Long.class
                )
                .setParameter("username", username)
                .getSingleResult();
        return count != null && count > 0;
    }
}