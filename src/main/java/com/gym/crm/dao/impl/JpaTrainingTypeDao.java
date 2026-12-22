package com.gym.crm.dao.impl;

import com.gym.crm.dao.TrainingTypeDao;
import com.gym.crm.model.TrainingType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Repository
@Slf4j
public class JpaTrainingTypeDao implements TrainingTypeDao {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Optional<TrainingType> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        log.debug("Finding training type by id={}", id);
        return Optional.ofNullable(entityManager.find(TrainingType.class, id));
    }

    @Override
    public Optional<TrainingType> findByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        String normalizedName = name.trim().toLowerCase(Locale.ROOT);
        log.debug("Finding training type by name='{}'", normalizedName);
        return entityManager.createQuery(
                        "SELECT tt FROM TrainingType tt WHERE LOWER(tt.trainingTypeName) = :name",
                        TrainingType.class
                )
                .setParameter("name", normalizedName)
                .getResultList()
                .stream()
                .findFirst();
    }

    @Override
    public List<TrainingType> findAll() {
        log.debug("Finding all training types");
        return entityManager.createQuery(
                        "SELECT tt FROM TrainingType tt ORDER BY tt.id ASC",
                        TrainingType.class
                )
                .getResultList();
    }
}