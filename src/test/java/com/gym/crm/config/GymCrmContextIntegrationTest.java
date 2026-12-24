package com.gym.crm.config;

import com.gym.crm.GymCrmApplication;
import com.gym.crm.dao.TraineeDao;
import com.gym.crm.dao.TrainerDao;
import com.gym.crm.dao.TrainingDao;
import com.gym.crm.dao.TrainingTypeDao;
import com.gym.crm.dao.UserDao;
import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.support.PostgresIntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GymCrmContextIntegrationTest extends PostgresIntegrationTestBase {

    @Test
    void fullEndToEndWorkflowCoversAllOperationsCriteriaFilteringAndCascadeDelete() {
        Trainee trainee = FACADE.createTrainee(new Trainee(
                LocalDate.of(2000, 5, 10),
                "10 Elm St",
                new User("John", "Smith", null, null, Boolean.TRUE)
        ));
        String traineeUsername = trainee.getUser().getUsername();
        String initialTraineePass = trainee.getUser().getPassword();
        assertEquals("John.Smith", traineeUsername);
        assertEquals(10, initialTraineePass.length());

        Trainer trainer1 = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "fitness"),
                new User("John", "Smith", null, null, Boolean.TRUE)
        ));
        String trainer1Username = trainer1.getUser().getUsername();
        String initialTrainer1Pass = trainer1.getUser().getPassword();
        assertEquals("John.Smith1", trainer1Username);

        Trainer trainer2 = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "yoga"),
                new User("Maya", "Brooks", null, null, Boolean.TRUE)
        ));
        String trainer2Username = trainer2.getUser().getUsername();
        String trainer2Pass = trainer2.getUser().getPassword();

        Trainer inactiveTrainer = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "stretching"),
                new User("Leo", "Grant", null, null, Boolean.TRUE)
        ));
        FACADE.deactivateTrainer(inactiveTrainer.getUser().getUsername(), inactiveTrainer.getUser().getPassword());

        assertTrue(FACADE.authenticateTrainee(traineeUsername, initialTraineePass));
        assertFalse(FACADE.authenticateTrainer(traineeUsername, initialTraineePass));
        assertTrue(FACADE.authenticateTrainer(trainer1Username, initialTrainer1Pass));
        assertFalse(FACADE.authenticateTrainee(trainer1Username, initialTrainer1Pass));

        String traineePass = "NewTrainee#1";
        FACADE.changeTraineePassword(traineeUsername, initialTraineePass, traineePass);
        assertFalse(FACADE.authenticateTrainee(traineeUsername, initialTraineePass));
        assertTrue(FACADE.authenticateTrainee(traineeUsername, traineePass));

        String trainer1Pass = "NewTrainer#1";
        FACADE.changeTrainerPassword(trainer1Username, initialTrainer1Pass, trainer1Pass);
        assertTrue(FACADE.authenticateTrainer(trainer1Username, trainer1Pass));

        Trainee updatedTrainee = FACADE.updateTrainee(traineeUsername, traineePass, new Trainee(
                LocalDate.of(2000, 5, 10),
                "20 Maple Ave",
                new User("Jonathan", "Smith", null, null, Boolean.TRUE)
        ));
        assertEquals("Jonathan", updatedTrainee.getUser().getFirstName());
        assertEquals("20 Maple Ave", updatedTrainee.getAddress());

        Trainer updatedTrainer = FACADE.updateTrainer(trainer1Username, trainer1Pass, new Trainer(
                new TrainingType(null, "yoga"),
                new User("Johnny", "Coach", null, null, Boolean.TRUE)
        ));
        assertEquals("Johnny", updatedTrainer.getUser().getFirstName());
        assertEquals("fitness", updatedTrainer.getSpecialization().getTrainingTypeName());

        assertThrows(IllegalStateException.class, () -> FACADE.activateTrainee(traineeUsername, traineePass));
        FACADE.deactivateTrainee(traineeUsername, traineePass);
        assertThrows(IllegalStateException.class, () -> FACADE.deactivateTrainee(traineeUsername, traineePass));
        FACADE.activateTrainee(traineeUsername, traineePass);

        List<Trainer> unassignedBefore = FACADE.getUnassignedActiveTrainers(traineeUsername, traineePass);
        assertEquals(2, unassignedBefore.size());

        Trainee assigned = FACADE.updateTraineeTrainersList(traineeUsername, traineePass, List.of(trainer1Username));
        assertEquals(1, assigned.getTrainers().size());

        Trainee loadedTrainee = FACADE.getTraineeByUsername(traineeUsername, traineePass);
        Trainer assignedFromDb = loadedTrainee.getTrainers().iterator().next();
        assertEquals(trainer1Username, assignedFromDb.getUser().getUsername());
        assertEquals("fitness", assignedFromDb.getSpecialization().getTrainingTypeName());

        Trainer loadedTrainer = FACADE.getTrainerByUsername(trainer1Username, trainer1Pass);
        assertEquals(1, loadedTrainer.getTrainees().size());
        assertEquals(traineeUsername, loadedTrainer.getTrainees().iterator().next().getUser().getUsername());

        List<Trainer> unassignedAfter = FACADE.getUnassignedActiveTrainers(traineeUsername, traineePass);
        assertEquals(1, unassignedAfter.size());
        assertEquals(trainer2Username, unassignedAfter.get(0).getUser().getUsername());

        assertThrows(EntityNotFoundException.class, () -> FACADE.updateTraineeTrainersList(
                traineeUsername, traineePass, List.of(trainer2Username, "No.Such.Trainer")));
        assertEquals(1, FACADE.getTraineeByUsername(traineeUsername, traineePass).getTrainers().size());

        LocalDate d1 = LocalDate.of(2026, 3, 1);
        LocalDate d2 = LocalDate.of(2026, 3, 15);
        FACADE.addTraining(traineeUsername, traineePass, traineeUsername, trainer1Username,
                "Strength 101", "fitness", d1, 50);
        FACADE.addTraining(trainer2Username, trainer2Pass, traineeUsername, trainer2Username,
                "Evening Yoga", "yoga", d2, 60);

        assertEquals(2, FACADE.getTraineeTrainings(traineeUsername, traineePass, null, null, null, null).size());
        assertEquals(1, FACADE.getTraineeTrainings(traineeUsername, traineePass, d1, d1, "Johnny Coach", "fitness").size());
        assertEquals(0, FACADE.getTraineeTrainings(traineeUsername, traineePass, null, null, "%", null).size());

        List<Training> trainer1Logs = FACADE.getTrainerTrainings(trainer1Username, trainer1Pass, d1, d2, "Jonathan");
        assertEquals(1, trainer1Logs.size());
        assertEquals("Strength 101", trainer1Logs.get(0).getTrainingName());
        assertEquals("Jonathan", trainer1Logs.get(0).getTrainee().getUser().getFirstName());

        FACADE.deleteTraineeByUsername(traineeUsername, traineePass);
        assertFalse(FACADE.authenticateTrainee(traineeUsername, traineePass));
        assertThrows(AuthenticationException.class, () -> FACADE.getTraineeByUsername(traineeUsername, traineePass));

        Trainer survivingTrainer = FACADE.getTrainerByUsername(trainer1Username, trainer1Pass);
        assertTrue(survivingTrainer.getTrainees().isEmpty());
        assertTrue(FACADE.getTrainerTrainings(trainer1Username, trainer1Pass, null, null, null).isEmpty());
    }

    @Test
    void daoReadAndLookupHelpersWorkAgainstSeededAndPersistedData() {
        TrainingTypeDao trainingTypeDao = CONTEXT.getBean(TrainingTypeDao.class);
        UserDao userDao = CONTEXT.getBean(UserDao.class);
        TraineeDao traineeDao = CONTEXT.getBean(TraineeDao.class);
        TrainerDao trainerDao = CONTEXT.getBean(TrainerDao.class);
        TrainingDao trainingDao = CONTEXT.getBean(TrainingDao.class);

        List<TrainingType> seededTypes = trainingTypeDao.findAll();
        assertFalse(seededTypes.isEmpty());
        TrainingType firstType = seededTypes.get(0);
        assertTrue(trainingTypeDao.findById(firstType.getId()).isPresent());
        assertTrue(trainingTypeDao.findByName(firstType.getTrainingTypeName()).isPresent());

        Trainee trainee = FACADE.createTrainee(new Trainee(
                LocalDate.of(1997, 8, 20), "5 Pine Rd",
                new User("Sara", "Lee", null, null, Boolean.TRUE)));
        Trainer trainer = FACADE.createTrainer(new Trainer(
                firstType,
                new User("Dan", "Park", null, null, Boolean.TRUE)));
        Training training = FACADE.addTraining(
                trainee.getUser().getUsername(), trainee.getUser().getPassword(),
                trainee.getUser().getUsername(), trainer.getUser().getUsername(),
                "Intro Session", firstType.getTrainingTypeName(), LocalDate.of(2026, 4, 1), 30);

        assertTrue(userDao.existsByUsername(trainee.getUser().getUsername()));
        assertTrue(userDao.findByUsername(trainee.getUser().getUsername()).isPresent());
        assertTrue(traineeDao.findById(trainee.getId()).isPresent());
        assertEquals(1, traineeDao.findAll().size());
        assertTrue(trainerDao.findById(trainer.getId()).isPresent());
        assertEquals(1, trainerDao.findAll().size());
        assertTrue(trainingDao.findById(training.getId()).isPresent());
        assertEquals(1, trainingDao.findAll().size());
        assertFalse(traineeDao.deleteByUsername("Does.Not.Exist"));
        assertTrue(trainerDao.findByUsernames(List.of()).isEmpty());
    }

    @Test
    void applicationMainExecutesWithoutError() {
        String prevUrl = System.getProperty("db.url");
        String prevUser = System.getProperty("db.username");
        String prevPass = System.getProperty("db.password");
        try {
            System.setProperty("db.url", POSTGRES.getJdbcUrl());
            System.setProperty("db.username", POSTGRES.getUsername());
            System.setProperty("db.password", POSTGRES.getPassword());

            assertDoesNotThrow(() -> GymCrmApplication.main(new String[0]));
        } finally {
            restoreProperty("db.url", prevUrl);
            restoreProperty("db.username", prevUser);
            restoreProperty("db.password", prevPass);
        }
    }

    private static void restoreProperty(String key, String previousValue) {
        if (previousValue == null) {
            System.clearProperty(key);
        } else {
            System.setProperty(key, previousValue);
        }
    }
}