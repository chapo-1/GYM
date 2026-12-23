package com.gym.crm.facade;

import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.service.TraineeService;
import com.gym.crm.service.TrainerService;
import com.gym.crm.service.TrainingService;
import com.gym.crm.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GymFacadeTest {

    @Mock
    private TraineeService traineeService;

    @Mock
    private TrainerService trainerService;

    @Mock
    private TrainingService trainingService;

    @Mock
    private UserService userService;

    private GymFacade facade;

    @BeforeEach
    void setUp() {
        facade = new GymFacade(traineeService, trainerService, trainingService, userService);
    }

    @Test
    void constructorRejectsNullServices() {
        assertThrows(NullPointerException.class, () -> new GymFacade(null, trainerService, trainingService, userService));
        assertThrows(NullPointerException.class, () -> new GymFacade(traineeService, null, trainingService, userService));
        assertThrows(NullPointerException.class, () -> new GymFacade(traineeService, trainerService, null, userService));
        assertThrows(NullPointerException.class, () -> new GymFacade(traineeService, trainerService, trainingService, null));
    }

    @Test
    void delegatesAllUserOperationsToUserService() {
        User user = new User("John", "Smith", "John.Smith", "pass", false);

        when(userService.authenticate("John.Smith", "pass")).thenReturn(true);
        when(userService.setActiveStatus("John.Smith", "pass", false)).thenReturn(user);

        assertTrue(facade.authenticateUser("John.Smith", "pass"));
        facade.changeUserPassword("John.Smith", "pass", "newPass");
        assertSame(user, facade.setUserActiveStatus("John.Smith", "pass", false));

        verify(userService).changePassword("John.Smith", "pass", "newPass");
    }

    @Test
    void delegatesAllTraineeOperationsToTraineeService() {
        Trainee trainee = new Trainee();
        Trainer trainer = new Trainer();
        List<String> trainerUsernames = List.of("Alex.Taylor");

        when(traineeService.create(trainee)).thenReturn(trainee);
        when(traineeService.authenticate("John.Smith", "pass")).thenReturn(true);
        when(traineeService.findByUsername("John.Smith", "pass")).thenReturn(trainee);
        when(traineeService.update("John.Smith", "pass", trainee)).thenReturn(trainee);
        when(traineeService.activate("John.Smith", "pass")).thenReturn(trainee);
        when(traineeService.deactivate("John.Smith", "pass")).thenReturn(trainee);
        when(traineeService.getUnassignedActiveTrainers("John.Smith", "pass")).thenReturn(List.of(trainer));
        when(traineeService.updateTrainersList("John.Smith", "pass", trainerUsernames)).thenReturn(trainee);

        assertSame(trainee, facade.createTrainee(trainee));
        assertTrue(facade.authenticateTrainee("John.Smith", "pass"));
        assertSame(trainee, facade.getTraineeByUsername("John.Smith", "pass"));
        facade.changeTraineePassword("John.Smith", "pass", "newPass");
        assertSame(trainee, facade.updateTrainee("John.Smith", "pass", trainee));
        assertSame(trainee, facade.activateTrainee("John.Smith", "pass"));
        assertSame(trainee, facade.deactivateTrainee("John.Smith", "pass"));
        facade.deleteTraineeByUsername("John.Smith", "pass");
        assertEquals(List.of(trainer), facade.getUnassignedActiveTrainers("John.Smith", "pass"));
        assertSame(trainee, facade.updateTraineeTrainersList("John.Smith", "pass", trainerUsernames));

        verify(traineeService).changePassword("John.Smith", "pass", "newPass");
        verify(traineeService).deleteByUsername("John.Smith", "pass");
    }

    @Test
    void delegatesAllTrainerOperationsToTrainerService() {
        Trainer trainer = new Trainer();

        when(trainerService.create(trainer)).thenReturn(trainer);
        when(trainerService.authenticate("Alex.Taylor", "pass")).thenReturn(true);
        when(trainerService.findByUsername("Alex.Taylor", "pass")).thenReturn(trainer);
        when(trainerService.update("Alex.Taylor", "pass", trainer)).thenReturn(trainer);
        when(trainerService.activate("Alex.Taylor", "pass")).thenReturn(trainer);
        when(trainerService.deactivate("Alex.Taylor", "pass")).thenReturn(trainer);

        assertSame(trainer, facade.createTrainer(trainer));
        assertTrue(facade.authenticateTrainer("Alex.Taylor", "pass"));
        assertSame(trainer, facade.getTrainerByUsername("Alex.Taylor", "pass"));
        facade.changeTrainerPassword("Alex.Taylor", "pass", "newPass");
        assertSame(trainer, facade.updateTrainer("Alex.Taylor", "pass", trainer));
        assertSame(trainer, facade.activateTrainer("Alex.Taylor", "pass"));
        assertSame(trainer, facade.deactivateTrainer("Alex.Taylor", "pass"));

        verify(trainerService).changePassword("Alex.Taylor", "pass", "newPass");
    }

    @Test
    void delegatesAllTrainingOperationsToTrainingService() {
        Training training = new Training();
        TrainingType yoga = new TrainingType(1L, "yoga");
        LocalDate from = LocalDate.of(2026, 2, 1);
        LocalDate to = LocalDate.of(2026, 2, 28);

        when(trainingService.addTraining(
                "John.Smith", "pass", "John.Smith", "Alex.Taylor", "HIIT", "fitness", from, 45))
                .thenReturn(training);
        when(trainingService.addTraining(
                "John.Smith", "pass", "John.Smith", "Alex.Taylor", "HIIT", from, 45))
                .thenReturn(training);
        when(trainingService.getTraineeTrainings("John.Smith", "pass", from, to, "Alex", "fitness"))
                .thenReturn(List.of(training));
        when(trainingService.getTrainerTrainings("Alex.Taylor", "pass", from, to, "John"))
                .thenReturn(List.of(training));
        when(trainingService.getAllTrainingTypes("John.Smith", "pass"))
                .thenReturn(List.of(yoga));

        assertSame(training, facade.addTraining(
                "John.Smith", "pass", "John.Smith", "Alex.Taylor", "HIIT", "fitness", from, 45));
        assertSame(training, facade.addTraining(
                "John.Smith", "pass", "John.Smith", "Alex.Taylor", "HIIT", from, 45));
        assertEquals(List.of(training), facade.getTraineeTrainings(
                "John.Smith", "pass", from, to, "Alex", "fitness"));
        assertEquals(List.of(training), facade.getTrainerTrainings(
                "Alex.Taylor", "pass", from, to, "John"));
        assertEquals(List.of(yoga), facade.getAllTrainingTypes("John.Smith", "pass"));
    }
}