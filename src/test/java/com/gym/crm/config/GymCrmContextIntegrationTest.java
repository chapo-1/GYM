package com.gym.crm.config;

import com.gym.crm.GymCrmApplication;
import com.gym.crm.facade.GymFacade;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.storage.StorageInitializationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.BeanCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class GymCrmContextIntegrationTest {

    @Test
    void springContextWiresSeparateStorageBeansLoadsSeedDataAndSupportsEndToEndWorkflow() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(AppConfig.class)) {

            assertInstanceOf(Map.class, context.getBean("traineeStorage"));
            assertInstanceOf(Map.class, context.getBean("trainerStorage"));
            assertInstanceOf(Map.class, context.getBean("trainingStorage"));

            GymFacade facade = context.getBean(GymFacade.class);

            assertEquals(2, facade.getAllTrainees().size());
            assertEquals(2, facade.getAllTrainers().size());
            assertEquals(2, facade.getAllTrainings().size());
            assertTrue(facade.getTraineeByUsername("John.Smith").isPresent());
            assertTrue(facade.getTrainerByUsername("Alex.Taylor").isPresent());

            Trainee createdTrainee = facade.createTrainee(new Trainee(
                    null, LocalDate.of(2000, 5, 10), "10 Elm St",
                    new User(null, "John", "Smith", null, null, true)));
            assertEquals(3L, createdTrainee.getId());
            assertEquals("John.Smith1", createdTrainee.getUser().getUsername());
            assertEquals(10, createdTrainee.getUser().getPassword().length());

            Trainer createdTrainer = facade.createTrainer(new Trainer(
                    null, new TrainingType(3L, "resistance"),
                    new User(null, "John", "Smith", null, null, true)));
            assertEquals(3L, createdTrainer.getId());
            assertEquals("John.Smith2", createdTrainer.getUser().getUsername());
            assertEquals(10, createdTrainer.getUser().getPassword().length());

            String originalPassword = createdTrainee.getUser().getPassword();
            createdTrainee.setAddress("20 Maple Ave");
            Trainee updatedTrainee = facade.updateTrainee(createdTrainee);
            assertEquals("20 Maple Ave", updatedTrainee.getAddress());
            assertEquals("John.Smith1", updatedTrainee.getUser().getUsername());
            assertEquals(originalPassword, updatedTrainee.getUser().getPassword());

            Training createdTraining = facade.createTraining(new Training(
                    null, createdTrainee.getId(), createdTrainer.getId(), "Strength 101",
                    new TrainingType(3L, "resistance"), LocalDate.of(2026, 4, 1), 50));
            assertEquals(3L, createdTraining.getId());
            assertTrue(facade.getTrainingById(3L).isPresent());

            facade.deleteTrainee(createdTrainee.getId());
            assertTrue(facade.getTraineeById(createdTrainee.getId()).isEmpty());
        }
    }

    @Test
    void springContextFailsFastWhenInitFileDoesNotExist() {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().getPropertySources().addFirst(
                    new MapPropertySource("missingFileOverride",
                            Map.of("storage.init.file.path", "classpath:data/missing.json")));
            context.register(AppConfig.class);

            BeanCreationException ex = assertThrows(BeanCreationException.class, context::refresh);
            assertInstanceOf(StorageInitializationException.class, ex.getMostSpecificCause());
        }
    }

    @Test
    void applicationMainExecutesWithoutError() {
        assertDoesNotThrow(() -> GymCrmApplication.main(new String[0]));
    }
}