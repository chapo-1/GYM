package com.gym.crm.facade;

import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.service.TraineeService;
import com.gym.crm.service.TrainerService;
import com.gym.crm.service.TrainingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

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

    private GymFacade facade;

    @BeforeEach
    void setUp() {
        facade = new GymFacade(traineeService, trainerService, trainingService);
    }

    @Test
    void constructorRejectsNullServices() {
        assertThrows(NullPointerException.class, () -> new GymFacade(null, trainerService, trainingService));
        assertThrows(NullPointerException.class, () -> new GymFacade(traineeService, null, trainingService));
        assertThrows(NullPointerException.class, () -> new GymFacade(traineeService, trainerService, null));
    }

    @Test
    void delegatesTraineeOperationsToTraineeService() {
        Trainee trainee = new Trainee();
        when(traineeService.create(trainee)).thenReturn(trainee);
        when(traineeService.update(trainee)).thenReturn(trainee);
        when(traineeService.findById(1L)).thenReturn(Optional.of(trainee));
        when(traineeService.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));
        when(traineeService.findAll()).thenReturn(List.of(trainee));

        assertSame(trainee, facade.createTrainee(trainee));
        assertSame(trainee, facade.updateTrainee(trainee));
        facade.deleteTrainee(1L);
        assertEquals(Optional.of(trainee), facade.getTraineeById(1L));
        assertEquals(Optional.of(trainee), facade.getTraineeByUsername("John.Smith"));
        assertEquals(List.of(trainee), facade.getAllTrainees());

        verify(traineeService).deleteById(1L);
    }

    @Test
    void delegatesTrainerOperationsToTrainerService() {
        Trainer trainer = new Trainer();
        when(trainerService.create(trainer)).thenReturn(trainer);
        when(trainerService.update(trainer)).thenReturn(trainer);
        when(trainerService.findById(2L)).thenReturn(Optional.of(trainer));
        when(trainerService.findByUsername("Alex.Taylor")).thenReturn(Optional.of(trainer));
        when(trainerService.findAll()).thenReturn(List.of(trainer));

        assertSame(trainer, facade.createTrainer(trainer));
        assertSame(trainer, facade.updateTrainer(trainer));
        assertEquals(Optional.of(trainer), facade.getTrainerById(2L));
        assertEquals(Optional.of(trainer), facade.getTrainerByUsername("Alex.Taylor"));
        assertEquals(List.of(trainer), facade.getAllTrainers());
    }

    @Test
    void delegatesTrainingOperationsToTrainingService() {
        Training training = new Training();
        when(trainingService.create(training)).thenReturn(training);
        when(trainingService.findById(3L)).thenReturn(Optional.of(training));
        when(trainingService.findAll()).thenReturn(List.of(training));

        assertSame(training, facade.createTraining(training));
        assertEquals(Optional.of(training), facade.getTrainingById(3L));
        assertEquals(List.of(training), facade.getAllTrainings());
    }
}