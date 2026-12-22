package com.gym.crm.dao;

import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.support.PostgresIntegrationTestBase;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JpaDaoIntegrationTest extends PostgresIntegrationTestBase {

    @Test
    void trainingCriteriaFiltersTraineeTrainingsByDatesNameTypeAndWildcards() {
        TrainingDao trainingDao = CONTEXT.getBean(TrainingDao.class);

        Trainee trainee = FACADE.createTrainee(new Trainee(
                LocalDate.of(1998, 4, 12), "10 Elm St",
                new User("John", "Smith", null, null, Boolean.TRUE)));
        Trainer trainerAlex = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "fitness"),
                new User("Alex", "Taylor", null, null, Boolean.TRUE)));
        Trainer trainerMaya = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "yoga"),
                new User("Maya", "Brooks", null, null, Boolean.TRUE)));

        String traineeUser = trainee.getUser().getUsername();
        String traineePass = trainee.getUser().getPassword();
        LocalDate jan10 = LocalDate.of(2026, 1, 10);
        LocalDate feb15 = LocalDate.of(2026, 2, 15);
        LocalDate mar20 = LocalDate.of(2026, 3, 20);

        FACADE.addTraining(traineeUser, traineePass, traineeUser, trainerAlex.getUser().getUsername(),
                "Winter HIIT", "fitness", jan10, 45);
        FACADE.addTraining(traineeUser, traineePass, traineeUser, trainerMaya.getUser().getUsername(),
                "Vinyasa Flow", "yoga", feb15, 60);
        FACADE.addTraining(traineeUser, traineePass, traineeUser, trainerAlex.getUser().getUsername(),
                "Spring Strength", "fitness", mar20, 50);

        assertEquals(3, trainingDao.findByTraineeUsernameAndCriteria(traineeUser, null, null, null, null).size());
        assertEquals(3, trainingDao.findByTraineeUsernameAndCriteria(traineeUser, null, null, "   ", "  ").size());

        assertEquals(2, trainingDao.findByTraineeUsernameAndCriteria(traineeUser, feb15, null, null, null).size());
        assertEquals(2, trainingDao.findByTraineeUsernameAndCriteria(traineeUser, null, feb15, null, null).size());
        List<Training> midWindow = trainingDao.findByTraineeUsernameAndCriteria(traineeUser, feb15, feb15, null, null);
        assertEquals(1, midWindow.size());
        assertEquals("Vinyasa Flow", midWindow.get(0).getTrainingName());

        assertEquals(2, trainingDao.findByTraineeUsernameAndCriteria(traineeUser, null, null, "alex", null).size());
        assertEquals(1, trainingDao.findByTraineeUsernameAndCriteria(traineeUser, null, null, "BROOKS", null).size());
        assertEquals(2, trainingDao.findByTraineeUsernameAndCriteria(traineeUser, null, null, "alex taylor", null).size());

        assertEquals(1, trainingDao.findByTraineeUsernameAndCriteria(traineeUser, null, null, null, "YOGA").size());
        List<Training> combined = trainingDao.findByTraineeUsernameAndCriteria(
                traineeUser, feb15, mar20, "taylor", "FITNESS");
        assertEquals(1, combined.size());
        assertEquals("Spring Strength", combined.get(0).getTrainingName());

        assertTrue(trainingDao.findByTraineeUsernameAndCriteria(traineeUser, null, null, "%", null).isEmpty());
        assertTrue(trainingDao.findByTraineeUsernameAndCriteria(traineeUser, null, null, "____", null).isEmpty());
    }

    @Test
    void trainingCriteriaFiltersTrainerTrainingsByDatesNameAndWildcards() {
        TrainingDao trainingDao = CONTEXT.getBean(TrainingDao.class);

        Trainer trainer = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "stretching"),
                new User("Liam", "Stone", null, null, Boolean.TRUE)));
        Trainee traineeSara = FACADE.createTrainee(new Trainee(
                LocalDate.of(1999, 6, 1), "1 Oak Rd",
                new User("Sara", "Connor", null, null, Boolean.TRUE)));
        Trainee traineeNoah = FACADE.createTrainee(new Trainee(
                LocalDate.of(1995, 9, 2), "2 Pine Rd",
                new User("Noah", "Reed", null, null, Boolean.TRUE)));

        String trainerUser = trainer.getUser().getUsername();
        String trainerPass = trainer.getUser().getPassword();
        LocalDate apr01 = LocalDate.of(2026, 4, 1);
        LocalDate apr15 = LocalDate.of(2026, 4, 15);

        FACADE.addTraining(trainerUser, trainerPass, traineeSara.getUser().getUsername(), trainerUser,
                "Interval Run", "stretching", apr01, 40);
        FACADE.addTraining(trainerUser, trainerPass, traineeNoah.getUser().getUsername(), trainerUser,
                "Hill Sprints", "stretching", apr15, 35);

        assertEquals(2, trainingDao.findByTrainerUsernameAndCriteria(trainerUser, null, null, "  ").size());
        assertEquals(1, trainingDao.findByTrainerUsernameAndCriteria(trainerUser, apr15, null, null).size());
        assertEquals(1, trainingDao.findByTrainerUsernameAndCriteria(trainerUser, null, apr01, null).size());
        assertEquals(1, trainingDao.findByTrainerUsernameAndCriteria(trainerUser, apr01, apr15, "sara connor").size());
        assertEquals(1, trainingDao.findByTrainerUsernameAndCriteria(trainerUser, null, null, "REED").size());
        assertTrue(trainingDao.findByTrainerUsernameAndCriteria(trainerUser, null, null, "%").isEmpty());
        assertTrue(trainingDao.findByTrainerUsernameAndCriteria(trainerUser, null, null, "_").isEmpty());
    }

    @Test
    void unassignedActiveTrainersAndFindByUsernamesHandleAllEdgeCases() {
        TrainerDao trainerDao = CONTEXT.getBean(TrainerDao.class);

        Trainee trainee = FACADE.createTrainee(new Trainee(
                null, null, new User("Jane", "Doe", null, null, Boolean.TRUE)));
        Trainer active1 = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "fitness"),
                new User("Coach", "Alpha", null, null, Boolean.TRUE)));
        Trainer active2 = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "yoga"),
                new User("Coach", "Beta", null, null, Boolean.TRUE)));
        Trainer inactive = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "stretching"),
                new User("Coach", "Inactive", null, null, Boolean.TRUE)));
        FACADE.deactivateTrainer(inactive.getUser().getUsername(), inactive.getUser().getPassword());

        String traineeUser = trainee.getUser().getUsername();
        String traineePass = trainee.getUser().getPassword();

        assertEquals(2, trainerDao.findUnassignedActiveByTraineeUsername(traineeUser).size());

        FACADE.updateTraineeTrainersList(traineeUser, traineePass, List.of(active1.getUser().getUsername()));
        List<Trainer> afterOne = trainerDao.findUnassignedActiveByTraineeUsername(traineeUser);
        assertEquals(1, afterOne.size());
        assertEquals(active2.getUser().getUsername(), afterOne.get(0).getUser().getUsername());

        FACADE.updateTraineeTrainersList(traineeUser, traineePass,
                List.of(active1.getUser().getUsername(), active2.getUser().getUsername()));
        assertTrue(trainerDao.findUnassignedActiveByTraineeUsername(traineeUser).isEmpty());

        List<Trainer> found = trainerDao.findByUsernames(List.of(
                active1.getUser().getUsername(), "Ghost.Trainer", inactive.getUser().getUsername()));
        assertEquals(2, found.size());
    }

    @Test
    void hardCascadeDeleteRemovesTraineeUserJoinRowsAndTrainingsWithoutTouchingTrainersOrTypes() throws Exception {
        long initialTrainingTypes = countRows("training_types");

        Trainee trainee = FACADE.createTrainee(new Trainee(
                LocalDate.of(2000, 1, 1), "50 Main St",
                new User("Delete", "Me", null, null, Boolean.TRUE)));
        Trainer trainer1 = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "fitness"),
                new User("Keep", "One", null, null, Boolean.TRUE)));
        Trainer trainer2 = FACADE.createTrainer(new Trainer(
                new TrainingType(null, "yoga"),
                new User("Keep", "Two", null, null, Boolean.TRUE)));

        String traineeUser = trainee.getUser().getUsername();
        String traineePass = trainee.getUser().getPassword();

        FACADE.updateTraineeTrainersList(traineeUser, traineePass,
                List.of(trainer1.getUser().getUsername(), trainer2.getUser().getUsername()));
        FACADE.addTraining(traineeUser, traineePass, traineeUser, trainer1.getUser().getUsername(),
                "Session 1", "fitness", LocalDate.of(2026, 5, 1), 45);
        FACADE.addTraining(traineeUser, traineePass, traineeUser, trainer2.getUser().getUsername(),
                "Session 2", "yoga", LocalDate.of(2026, 5, 2), 60);

        assertEquals(3, countRows("users"));
        assertEquals(1, countRows("trainees"));
        assertEquals(2, countRows("trainers"));
        assertEquals(2, countRows("trainee2trainer"));
        assertEquals(2, countRows("trainings"));

        FACADE.deleteTraineeByUsername(traineeUser, traineePass);

        assertEquals(0, countRows("trainees"));
        assertEquals(0, countRows("trainee2trainer"));
        assertEquals(0, countRows("trainings"));
        assertEquals(2, countRows("users"));
        assertEquals(2, countRows("trainers"));
        assertEquals(initialTrainingTypes, countRows("training_types"));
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