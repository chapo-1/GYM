package com.gym.crm.service;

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
import com.gym.crm.service.impl.TrainingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainingServiceImplTest {

    @Mock
    private TrainingDao trainingDao;

    @Mock
    private TraineeDao traineeDao;

    @Mock
    private TrainerDao trainerDao;

    @Mock
    private TrainingTypeDao trainingTypeDao;

    @Mock
    private UserDao userDao;

    private TrainingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainingServiceImpl();
        service.setTrainingDao(trainingDao);
        service.setTraineeDao(traineeDao);
        service.setTrainerDao(trainerDao);
        service.setTrainingTypeDao(trainingTypeDao);
        service.setUserDao(userDao);
    }

    @Test
    void settersRejectNullDependencies() {
        assertThrows(NullPointerException.class, () -> service.setTrainingDao(null));
        assertThrows(NullPointerException.class, () -> service.setTraineeDao(null));
        assertThrows(NullPointerException.class, () -> service.setTrainerDao(null));
        assertThrows(NullPointerException.class, () -> service.setTrainingTypeDao(null));
        assertThrows(NullPointerException.class, () -> service.setUserDao(null));
    }

    @Test
    void addTrainingAuthenticatesResolvesEntitiesTrimsNameAndSaves() {
        User authUser = new User("John", "Smith", "John.Smith", "Pass123456", Boolean.TRUE);
        Trainee trainee = new Trainee(LocalDate.of(1998, 1, 1), "Elm St", authUser);
        TrainingType fitness = new TrainingType(1L, "fitness");
        Trainer trainer = new Trainer(fitness, new User("Alex", "Taylor", "Alex.Taylor", "CoachPass1", Boolean.TRUE));
        LocalDate date = LocalDate.of(2026, 2, 10);

        when(userDao.findByUsername("John.Smith")).thenReturn(Optional.of(authUser));
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername("Alex.Taylor")).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.findByName("fitness")).thenReturn(Optional.of(fitness));
        when(trainingDao.save(any(Training.class))).thenAnswer(inv -> inv.getArgument(0));

        Training saved = service.addTraining(
                " John.Smith ", "Pass123456",
                " John.Smith ", " Alex.Taylor ",
                "  Morning HIIT  ", " fitness ", date, 60
        );

        assertEquals("Morning HIIT", saved.getTrainingName());
        assertSame(trainee, saved.getTrainee());
        assertSame(trainer, saved.getTrainer());
        assertSame(fitness, saved.getTrainingType());
        assertEquals(date, saved.getTrainingDate());
        assertEquals(60, saved.getTrainingDuration());
        verify(trainingDao).save(any(Training.class));
    }

    @Test
    void addTrainingRejectsBadAuthentication() {
        User authUser = new User("John", "Smith", "John.Smith", "Pass123456", Boolean.TRUE);
        LocalDate date = LocalDate.of(2026, 2, 10);

        assertThrows(AuthenticationException.class, () -> service.addTraining(
                "  ", "Pass123456", "John.Smith", "Alex.Taylor", "HIIT", "fitness", date, 45));
        assertThrows(AuthenticationException.class, () -> service.addTraining(
                "John.Smith", "", "John.Smith", "Alex.Taylor", "HIIT", "fitness", date, 45));

        when(userDao.findByUsername("Missing")).thenReturn(Optional.empty());
        assertThrows(AuthenticationException.class, () -> service.addTraining(
                "Missing", "Pass123456", "John.Smith", "Alex.Taylor", "HIIT", "fitness", date, 45));

        when(userDao.findByUsername("John.Smith")).thenReturn(Optional.of(authUser));
        assertThrows(AuthenticationException.class, () -> service.addTraining(
                "John.Smith", "WrongPass", "John.Smith", "Alex.Taylor", "HIIT", "fitness", date, 45));

        verifyNoInteractions(trainingDao);
    }

    @Test
    void addTrainingThrowsWhenTraineeTrainerOrTypeDoesNotExist() {
        User authUser = new User("John", "Smith", "John.Smith", "Pass123456", Boolean.TRUE);
        Trainee trainee = new Trainee(null, null, authUser);
        Trainer trainer = new Trainer(new TrainingType(1L, "fitness"),
                new User("Alex", "Taylor", "Alex.Taylor", "CoachPass1", Boolean.TRUE));
        LocalDate date = LocalDate.of(2026, 2, 10);

        when(userDao.findByUsername("John.Smith")).thenReturn(Optional.of(authUser));

        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.addTraining(
                "John.Smith", "Pass123456", "John.Smith", "Alex.Taylor", "HIIT", "fitness", date, 45));

        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername("Alex.Taylor")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.addTraining(
                "John.Smith", "Pass123456", "John.Smith", "Alex.Taylor", "HIIT", "fitness", date, 45));

        when(trainerDao.findByUsername("Alex.Taylor")).thenReturn(Optional.of(trainer));
        when(trainingTypeDao.findByName("unknown")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.addTraining(
                "John.Smith", "Pass123456", "John.Smith", "Alex.Taylor", "HIIT", "unknown", date, 45));

        verifyNoInteractions(trainingDao);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidTrainingInputs")
    void addTrainingRejectsInvalidInputs(String scenario,
                                         String traineeUsername,
                                         String trainerUsername,
                                         String trainingName,
                                         String trainingTypeName,
                                         LocalDate date,
                                         Integer duration) {
        User authUser = new User("John", "Smith", "John.Smith", "Pass123456", Boolean.TRUE);
        when(userDao.findByUsername("John.Smith")).thenReturn(Optional.of(authUser));

        assertThrows(IllegalArgumentException.class, () -> service.addTraining(
                "John.Smith", "Pass123456",
                traineeUsername, trainerUsername, trainingName, trainingTypeName, date, duration));
        verifyNoInteractions(traineeDao, trainerDao, trainingTypeDao, trainingDao);
    }

    private static Stream<Arguments> invalidTrainingInputs() {
        LocalDate date = LocalDate.of(2026, 2, 10);
        return Stream.of(
                Arguments.of("blank trainee", " ", "Alex.Taylor", "HIIT", "fitness", date, 30),
                Arguments.of("null trainee", null, "Alex.Taylor", "HIIT", "fitness", date, 30),
                Arguments.of("blank trainer", "John.Smith", "  ", "HIIT", "fitness", date, 30),
                Arguments.of("null trainer", "John.Smith", null, "HIIT", "fitness", date, 30),
                Arguments.of("blank trainingName", "John.Smith", "Alex.Taylor", "  ", "fitness", date, 30),
                Arguments.of("blank trainingType", "John.Smith", "Alex.Taylor", "HIIT", " ", date, 30),
                Arguments.of("null date", "John.Smith", "Alex.Taylor", "HIIT", "fitness", null, 30),
                Arguments.of("null duration", "John.Smith", "Alex.Taylor", "HIIT", "fitness", date, null),
                Arguments.of("zero duration", "John.Smith", "Alex.Taylor", "HIIT", "fitness", date, 0),
                Arguments.of("negative duration", "John.Smith", "Alex.Taylor", "HIIT", "fitness", date, -10)
        );
    }

    @Test
    void getTraineeTrainingsAuthenticatesValidatesDateRangeAndDelegates() {
        Trainee trainee = new Trainee(null, null,
                new User("John", "Smith", "John.Smith", "Pass123456", Boolean.TRUE));
        Training training = new Training();
        LocalDate from = LocalDate.of(2026, 2, 1);
        LocalDate to = LocalDate.of(2026, 2, 28);

        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));
        when(trainingDao.findByTraineeUsernameAndCriteria("John.Smith", from, to, "Alex", "fitness"))
                .thenReturn(List.of(training));

        List<Training> result = service.getTraineeTrainings(
                " John.Smith ", "Pass123456", from, to, "Alex", "fitness");
        assertEquals(List.of(training), result);

        assertThrows(IllegalArgumentException.class,
                () -> service.getTraineeTrainings("John.Smith", "Pass123456", to, from, null, null));
        assertThrows(AuthenticationException.class,
                () -> service.getTraineeTrainings("John.Smith", "WrongPass", null, null, null, null));
        assertThrows(AuthenticationException.class,
                () -> service.getTraineeTrainings("  ", "Pass123456", null, null, null, null));

        when(traineeDao.findByUsername("Missing")).thenReturn(Optional.empty());
        assertThrows(AuthenticationException.class,
                () -> service.getTraineeTrainings("Missing", "Pass123456", null, null, null, null));
    }

    @Test
    void getTrainerTrainingsAuthenticatesValidatesDateRangeAndDelegates() {
        Trainer trainer = new Trainer(new TrainingType(1L, "yoga"),
                new User("Alex", "Taylor", "Alex.Taylor", "CoachPass1", Boolean.TRUE));
        Training training = new Training();
        LocalDate from = LocalDate.of(2026, 2, 1);
        LocalDate to = LocalDate.of(2026, 2, 28);

        when(trainerDao.findByUsername("Alex.Taylor")).thenReturn(Optional.of(trainer));
        when(trainingDao.findByTrainerUsernameAndCriteria("Alex.Taylor", from, to, "John"))
                .thenReturn(List.of(training));

        List<Training> result = service.getTrainerTrainings(
                " Alex.Taylor ", "CoachPass1", from, to, "John");
        assertEquals(List.of(training), result);

        assertThrows(IllegalArgumentException.class,
                () -> service.getTrainerTrainings("Alex.Taylor", "CoachPass1", to, from, null));
        assertThrows(AuthenticationException.class,
                () -> service.getTrainerTrainings("Alex.Taylor", "WrongPass", null, null, null));
        assertThrows(AuthenticationException.class,
                () -> service.getTrainerTrainings("  ", "CoachPass1", null, null, null));

        when(trainerDao.findByUsername("Missing")).thenReturn(Optional.empty());
        assertThrows(AuthenticationException.class,
                () -> service.getTrainerTrainings("Missing", "CoachPass1", null, null, null));
    }
}