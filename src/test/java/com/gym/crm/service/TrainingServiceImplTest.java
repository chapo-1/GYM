package com.gym.crm.service;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.dao.TrainerDao;
import com.gym.crm.dao.TrainingDao;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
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

    private TrainingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainingServiceImpl();
        service.setTrainingDao(trainingDao);
        service.setTraineeDao(traineeDao);
        service.setTrainerDao(trainerDao);
    }

    @Test
    void settersRejectNullDependencies() {
        assertThrows(NullPointerException.class, () -> service.setTrainingDao(null));
        assertThrows(NullPointerException.class, () -> service.setTraineeDao(null));
        assertThrows(NullPointerException.class, () -> service.setTrainerDao(null));
    }

    @Test
    void createTrimsNameAndSavesWhenTraineeAndTrainerExist() {
        Training input = new Training(null, 1L, 2L, "  Morning HIIT  ",
                new TrainingType(1L, "fitness"), LocalDate.of(2026, 2, 10), 60);

        when(traineeDao.findById(1L)).thenReturn(Optional.of(new Trainee()));
        when(trainerDao.findById(2L)).thenReturn(Optional.of(new Trainer()));
        when(trainingDao.save(any(Training.class))).thenAnswer(inv -> {
            Training saved = new Training(inv.getArgument(0));
            saved.setId(10L);
            return saved;
        });

        Training result = service.create(input);

        assertEquals(10L, result.getId());
        assertEquals("Morning HIIT", result.getTrainingName());
        verify(trainingDao).save(any(Training.class));
    }

    @Test
    void createThrowsWhenTraineeOrTrainerDoesNotExist() {
        Training training = new Training(null, 1L, 2L, "HIIT",
                new TrainingType(1L, "fitness"), LocalDate.of(2026, 2, 10), 45);

        when(traineeDao.findById(1L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.create(training));

        when(traineeDao.findById(1L)).thenReturn(Optional.of(new Trainee()));
        when(trainerDao.findById(2L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.create(training));

        verifyNoInteractions(trainingDao);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidTrainings")
    void createRejectsInvalidTraining(String scenario, Training invalid) {
        assertThrows(IllegalArgumentException.class, () -> service.create(invalid));
        verifyNoInteractions(traineeDao, trainerDao, trainingDao);
    }

    private static Stream<Arguments> invalidTrainings() {
        TrainingType yoga = new TrainingType(1L, "yoga");
        LocalDate date = LocalDate.of(2026, 2, 10);

        return Stream.of(
                Arguments.of("null training", null),
                Arguments.of("null traineeId", new Training(null, null, 2L, "T", yoga, date, 30)),
                Arguments.of("null trainerId", new Training(null, 1L, null, "T", yoga, date, 30)),
                Arguments.of("blank trainingName", new Training(null, 1L, 2L, "   ", yoga, date, 30)),
                Arguments.of("null trainingType", new Training(null, 1L, 2L, "T", null, date, 30)),
                Arguments.of("blank trainingTypeName", new Training(null, 1L, 2L, "T", new TrainingType(1L, " "), date, 30)),
                Arguments.of("null trainingDate", new Training(null, 1L, 2L, "T", yoga, null, 30)),
                Arguments.of("null duration", new Training(null, 1L, 2L, "T", yoga, date, null)),
                Arguments.of("zero duration", new Training(null, 1L, 2L, "T", yoga, date, 0)),
                Arguments.of("negative duration", new Training(null, 1L, 2L, "T", yoga, date, -15))
        );
    }

    @Test
    void selectOperationsDelegateAndValidateArguments() {
        Training training = new Training(1L, 1L, 2L, "Yoga",
                new TrainingType(1L, "yoga"), LocalDate.of(2026, 2, 10), 45);

        when(trainingDao.findById(1L)).thenReturn(Optional.of(training));
        when(trainingDao.findAll()).thenReturn(List.of(training));

        assertEquals(Optional.of(training), service.findById(1L));
        assertEquals(List.of(training), service.findAll());
        assertThrows(IllegalArgumentException.class, () -> service.findById(null));
    }
}