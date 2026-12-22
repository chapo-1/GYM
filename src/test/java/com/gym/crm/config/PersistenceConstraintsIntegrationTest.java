package com.gym.crm.config;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.support.PostgresIntegrationTestBase;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceUtil;
import org.hibernate.LazyInitializationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PersistenceConstraintsIntegrationTest extends PostgresIntegrationTestBase {

    @Test
    void duplicateUsernameViolatesUniqueConstraintAndTranslatesToSpringException() throws Exception {
        TraineeDao traineeDao = CONTEXT.getBean(TraineeDao.class);

        Trainee first = FACADE.createTrainee(new Trainee(
                null, "10 Elm St", new User("John", "Smith", null, null, Boolean.TRUE)));
        String existingUsername = first.getUser().getUsername();

        Trainee duplicate = new Trainee(
                null, "20 Oak St", new User("Other", "Person", existingUsername, "Pass123456", Boolean.TRUE));

        assertThrows(DataIntegrityViolationException.class, () ->
                TX_TEMPLATE.executeWithoutResult(status -> traineeDao.save(duplicate)));

        assertEquals(1, countRows("users"));
        assertEquals(1, countRows("trainees"));
    }

    @Test
    void nullRequiredColumnTranslatesToDataIntegrityViolationException() throws Exception {
        TraineeDao traineeDao = CONTEXT.getBean(TraineeDao.class);

        Trainee invalid = new Trainee(
                null, null, new User(null, "Smith", "Null.First", "Pass123456", Boolean.TRUE));

        assertThrows(DataIntegrityViolationException.class, () ->
                TX_TEMPLATE.executeWithoutResult(status -> traineeDao.save(invalid)));

        assertEquals(0, countRows("users"));
        assertEquals(0, countRows("trainees"));
    }

    @Test
    void runtimeExceptionRollsBackEntireTransactionAtomically() throws Exception {
        TraineeDao traineeDao = CONTEXT.getBean(TraineeDao.class);

        assertThrows(IllegalStateException.class, () ->
                TX_TEMPLATE.executeWithoutResult(status -> {
                    traineeDao.save(new Trainee(
                            LocalDate.of(1999, 1, 1),
                            "Rollback St",
                            new User("Roll", "Back", "Roll.Back", "Pass123456", Boolean.TRUE)));
                    throw new IllegalStateException("Simulated failure after persist");
                }));

        assertEquals(0, countRows("users"));
        assertEquals(0, countRows("trainees"));
    }

    @Test
    void entityAssociationsAreLazyByDefaultAndEagerlyFetchedByProfileQueries() {
        EntityManagerFactory emf = CONTEXT.getBean(EntityManagerFactory.class);
        PersistenceUtil persistenceUtil = Persistence.getPersistenceUtil();

        Trainee trainee = FACADE.createTrainee(new Trainee(
                LocalDate.of(1997, 3, 10), "5 Lake Ave",
                new User("Lazy", "Trainee", null, null, Boolean.TRUE)));
        Trainer trainer = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "yoga"),
                new User("Lazy", "Trainer", null, null, Boolean.TRUE)));

        String traineeUser = trainee.getUser().getUsername();
        String traineePass = trainee.getUser().getPassword();
        String trainerUser = trainer.getUser().getUsername();
        String trainerPass = trainer.getUser().getPassword();

        FACADE.updateTraineeTrainersList(traineeUser, traineePass, List.of(trainerUser));
        Training training = FACADE.addTraining(
                traineeUser, traineePass, traineeUser, trainerUser,
                "Morning Yoga", "yoga", LocalDate.of(2026, 6, 1), 45);

        Trainee detachedTrainee;
        Trainer detachedTrainer;
        Training detachedTraining;
        try (EntityManager em = emf.createEntityManager()) {
            detachedTrainee = em.find(Trainee.class, trainee.getId());
            em.clear();
            detachedTrainer = em.find(Trainer.class, trainer.getId());
            em.clear();
            detachedTraining = em.find(Training.class, training.getId());
        }

        assertFalse(persistenceUtil.isLoaded(detachedTrainee, "user"));
        assertFalse(persistenceUtil.isLoaded(detachedTrainee, "trainers"));
        assertFalse(persistenceUtil.isLoaded(detachedTrainer, "user"));
        assertFalse(persistenceUtil.isLoaded(detachedTrainer, "specialization"));
        assertFalse(persistenceUtil.isLoaded(detachedTrainer, "trainees"));
        assertFalse(persistenceUtil.isLoaded(detachedTraining, "trainee"));
        assertFalse(persistenceUtil.isLoaded(detachedTraining, "trainer"));
        assertFalse(persistenceUtil.isLoaded(detachedTraining, "trainingType"));
        assertThrows(LazyInitializationException.class, () -> detachedTrainee.getTrainers().size());

        Trainee fetchedTrainee = FACADE.getTraineeByUsername(traineeUser, traineePass);
        assertTrue(persistenceUtil.isLoaded(fetchedTrainee, "user"));
        assertTrue(persistenceUtil.isLoaded(fetchedTrainee, "trainers"));

        Trainer fetchedTrainer = FACADE.getTrainerByUsername(trainerUser, trainerPass);
        assertTrue(persistenceUtil.isLoaded(fetchedTrainer, "user"));
        assertTrue(persistenceUtil.isLoaded(fetchedTrainer, "specialization"));
        assertTrue(persistenceUtil.isLoaded(fetchedTrainer, "trainees"));
    }

    private static long countRows(String tableName) throws Exception {
        try (Connection connection = DATA_SOURCE.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM " + tableName)) {
            assertTrue(rs.next());
            return rs.getLong(1);
        }
    }
}