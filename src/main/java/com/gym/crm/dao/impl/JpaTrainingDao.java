package com.gym.crm.dao.impl;

import com.gym.crm.dao.TrainingDao;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Fetch;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Repository
@Slf4j
public class JpaTrainingDao implements TrainingDao {

    private static final char LIKE_ESCAPE_CHAR = '\\';

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Training save(Training training) {
        entityManager.persist(training);
        log.info("Persisted training id={}, name='{}', date={}",
                training.getId(), training.getTrainingName(), training.getTrainingDate());
        return training;
    }

    @Override
    public Optional<Training> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        log.debug("Finding training by id={}", id);
        return Optional.ofNullable(entityManager.find(Training.class, id));
    }

    @Override
    public List<Training> findAll() {
        log.debug("Finding all trainings");
        return entityManager.createQuery(
                        "SELECT t FROM Training t " +
                                "JOIN FETCH t.trainee tn " +
                                "JOIN FETCH tn.user " +
                                "JOIN FETCH t.trainer tr " +
                                "JOIN FETCH tr.user " +
                                "JOIN FETCH tr.specialization " +
                                "JOIN FETCH t.trainingType " +
                                "ORDER BY t.trainingDate DESC, t.id ASC",
                        Training.class
                )
                .getResultList();
    }

    @Override
    public List<Training> findByTraineeUsernameAndCriteria(String traineeUsername,
                                                           LocalDate fromDate,
                                                           LocalDate toDate,
                                                           String trainerName,
                                                           String trainingTypeName) {
        if (traineeUsername == null || traineeUsername.isBlank()) {
            return List.of();
        }
        log.debug("Searching trainings for trainee='{}', fromDate={}, toDate={}, hasTrainerFilter={}, type='{}'",
                traineeUsername, fromDate, toDate, trainerName != null && !trainerName.isBlank(), trainingTypeName);

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Training> cq = cb.createQuery(Training.class);
        Root<Training> root = cq.from(Training.class);

        Fetch<Training, Trainee> traineeFetch = root.fetch("trainee", JoinType.INNER);
        Fetch<Trainee, User> traineeUserFetch = traineeFetch.fetch("user", JoinType.INNER);
        Fetch<Training, Trainer> trainerFetch = root.fetch("trainer", JoinType.INNER);
        Fetch<Trainer, User> trainerUserFetch = trainerFetch.fetch("user", JoinType.INNER);
        trainerFetch.fetch("specialization", JoinType.INNER);
        Fetch<Training, TrainingType> typeFetch = root.fetch("trainingType", JoinType.INNER);

        Join<Trainee, User> traineeUserJoin = (Join<Trainee, User>) traineeUserFetch;
        Join<Trainer, User> trainerUserJoin = (Join<Trainer, User>) trainerUserFetch;
        Join<Training, TrainingType> typeJoin = (Join<Training, TrainingType>) typeFetch;

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.equal(traineeUserJoin.get("username"), traineeUsername));
        addDateRangePredicates(cb, root, fromDate, toDate, predicates);
        addNamePredicateIfPresent(cb, trainerUserJoin, trainerName, predicates);

        if (trainingTypeName != null && !trainingTypeName.isBlank()) {
            predicates.add(cb.equal(
                    cb.lower(typeJoin.get("trainingTypeName")),
                    trainingTypeName.trim().toLowerCase(Locale.ROOT)
            ));
        }

        cq.select(root)
                .where(predicates.toArray(Predicate[]::new))
                .orderBy(cb.desc(root.get("trainingDate")), cb.asc(root.get("id")));

        return entityManager.createQuery(cq).getResultList();
    }

    @Override
    public List<Training> findByTrainerUsernameAndCriteria(String trainerUsername,
                                                           LocalDate fromDate,
                                                           LocalDate toDate,
                                                           String traineeName) {
        if (trainerUsername == null || trainerUsername.isBlank()) {
            return List.of();
        }
        log.debug("Searching trainings for trainer='{}', fromDate={}, toDate={}, hasTraineeFilter={}",
                trainerUsername, fromDate, toDate, traineeName != null && !traineeName.isBlank());

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Training> cq = cb.createQuery(Training.class);
        Root<Training> root = cq.from(Training.class);

        Fetch<Training, Trainee> traineeFetch = root.fetch("trainee", JoinType.INNER);
        Fetch<Trainee, User> traineeUserFetch = traineeFetch.fetch("user", JoinType.INNER);
        Fetch<Training, Trainer> trainerFetch = root.fetch("trainer", JoinType.INNER);
        Fetch<Trainer, User> trainerUserFetch = trainerFetch.fetch("user", JoinType.INNER);
        trainerFetch.fetch("specialization", JoinType.INNER);
        root.fetch("trainingType", JoinType.INNER);

        Join<Trainee, User> traineeUserJoin = (Join<Trainee, User>) traineeUserFetch;
        Join<Trainer, User> trainerUserJoin = (Join<Trainer, User>) trainerUserFetch;

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.equal(trainerUserJoin.get("username"), trainerUsername));
        addDateRangePredicates(cb, root, fromDate, toDate, predicates);
        addNamePredicateIfPresent(cb, traineeUserJoin, traineeName, predicates);

        cq.select(root)
                .where(predicates.toArray(Predicate[]::new))
                .orderBy(cb.desc(root.get("trainingDate")), cb.asc(root.get("id")));

        return entityManager.createQuery(cq).getResultList();
    }

    private void addDateRangePredicates(CriteriaBuilder cb,
                                        Root<Training> root,
                                        LocalDate fromDate,
                                        LocalDate toDate,
                                        List<Predicate> predicates) {
        Expression<LocalDate> trainingDate = root.get("trainingDate");
        if (fromDate != null) {
            predicates.add(cb.greaterThanOrEqualTo(trainingDate, fromDate));
        }
        if (toDate != null) {
            predicates.add(cb.lessThanOrEqualTo(trainingDate, toDate));
        }
    }

    private void addNamePredicateIfPresent(CriteriaBuilder cb,
                                           Join<?, User> userJoin,
                                           String name,
                                           List<Predicate> predicates) {
        if (name == null || name.isBlank()) {
            return;
        }
        String pattern = "%" + escapeLikePattern(name.trim().toLowerCase(Locale.ROOT)) + "%";
        Expression<String> firstName = cb.lower(userJoin.get("firstName"));
        Expression<String> lastName = cb.lower(userJoin.get("lastName"));
        Expression<String> fullName = cb.concat(cb.concat(firstName, " "), lastName);
        Expression<String> username = cb.lower(userJoin.get("username"));

        predicates.add(cb.or(
                cb.like(firstName, pattern, LIKE_ESCAPE_CHAR),
                cb.like(lastName, pattern, LIKE_ESCAPE_CHAR),
                cb.like(fullName, pattern, LIKE_ESCAPE_CHAR),
                cb.like(username, pattern, LIKE_ESCAPE_CHAR)
        ));
    }

    private String escapeLikePattern(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}