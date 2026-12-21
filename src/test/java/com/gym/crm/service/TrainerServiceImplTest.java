package com.gym.crm.service;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.dao.TrainerDao;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.service.impl.TrainerServiceImpl;
import com.gym.crm.util.CredentialsGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainerServiceImplTest {

    @Mock
    private TrainerDao trainerDao;

    @Mock
    private TraineeDao traineeDao;

    private TrainerServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainerServiceImpl();
        service.setTrainerDao(trainerDao);
        service.setTraineeDao(traineeDao);
        service.setCredentialsGenerator(new CredentialsGenerator());
    }

    @Test
    void settersRejectNullDependencies() {
        assertThrows(NullPointerException.class, () -> service.setTrainerDao(null));
        assertThrows(NullPointerException.class, () -> service.setTraineeDao(null));
        assertThrows(NullPointerException.class, () -> service.setCredentialsGenerator(null));
    }

    @Test
    void createGeneratesUniqueUsernameAcrossRolesAndRandomPassword() {
        Trainer input = new Trainer(null, new TrainingType(1L, "yoga"),
                new User(null, " Alex ", " Taylor ", null, null, false));

        when(traineeDao.existsByUsername("Alex.Taylor")).thenReturn(true);
        when(traineeDao.existsByUsername("Alex.Taylor1")).thenReturn(false);
        when(trainerDao.existsByUsername("Alex.Taylor1")).thenReturn(false);
        when(trainerDao.save(any(Trainer.class))).thenAnswer(inv -> {
            Trainer saved = new Trainer(inv.getArgument(0));
            saved.setId(3L);
            return saved;
        });

        Trainer result = service.create(input);

        assertEquals(3L, result.getId());
        assertEquals("Alex", result.getUser().getFirstName());
        assertEquals("Taylor", result.getUser().getLastName());
        assertEquals("Alex.Taylor1", result.getUser().getUsername());
        assertEquals(CredentialsGenerator.PASSWORD_LENGTH, result.getUser().getPassword().length());
        assertTrue(result.getUser().isActive());
    }

    @Test
    void createRejectsInvalidUserOrSpecialization() {
        TrainingType yoga = new TrainingType(1L, "yoga");
        User validUser = new User(null, "Alex", "Taylor", null, null, true);

        assertThrows(IllegalArgumentException.class, () -> service.create(null));
        assertThrows(IllegalArgumentException.class, () -> service.create(new Trainer(null, yoga, null)));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new Trainer(null, yoga, new User(null, "", "Taylor", null, null, true))));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new Trainer(null, yoga, new User(null, "Alex", "   ", null, null, true))));
        assertThrows(IllegalArgumentException.class, () -> service.create(new Trainer(null, null, validUser)));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new Trainer(null, new TrainingType(1L, "  "), validUser)));
        verifyNoInteractions(trainerDao, traineeDao);
    }

    @Test
    void updatePreservesCredentialsAndUpdatesOrKeepsSpecialization() {
        Trainer existing = new Trainer(2L, new TrainingType(1L, "yoga"),
                new User(20L, "Alex", "Taylor", "Alex.Taylor", "OrigPass99", true));

        when(trainerDao.findById(2L)).thenReturn(Optional.of(existing));
        when(trainerDao.update(any(Trainer.class))).thenAnswer(inv -> Optional.of(inv.getArgument(0)));

        Trainer updateWithSpec = new Trainer(2L, new TrainingType(2L, "fitness"),
                new User(999L, "Alexander", "Taylor", "Changed", "ChangedPass", false));
        Trainer updated1 = service.update(updateWithSpec);
        assertEquals("fitness", updated1.getSpecialization().getTrainingTypeName());
        assertEquals("Alexander", updated1.getUser().getFirstName());
        assertEquals(20L, updated1.getUser().getId());
        assertEquals("Alex.Taylor", updated1.getUser().getUsername());
        assertEquals("OrigPass99", updated1.getUser().getPassword());
        assertFalse(updated1.getUser().isActive());

        Trainer updateWithoutSpec = new Trainer(2L, null,
                new User(null, "Alex", "Taylor", null, null, true));
        Trainer updated2 = service.update(updateWithoutSpec);
        assertEquals("yoga", updated2.getSpecialization().getTrainingTypeName());
    }

    @Test
    void updateRejectsNullIdBlankSpecializationOrMissingTrainer() {
        User validUser = new User(null, "Alex", "Taylor", null, null, true);

        assertThrows(IllegalArgumentException.class,
                () -> service.update(new Trainer(null, new TrainingType(1L, "yoga"), validUser)));

        Trainer missing = new Trainer(99L, new TrainingType(1L, "yoga"), validUser);
        when(trainerDao.findById(99L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.update(missing));

        when(trainerDao.findById(99L)).thenReturn(Optional.of(missing));
        assertThrows(IllegalArgumentException.class,
                () -> service.update(new Trainer(99L, new TrainingType(1L, "  "), validUser)));

        when(trainerDao.update(any(Trainer.class))).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.update(missing));
    }

    @Test
    void selectOperationsDelegateAndValidateArguments() {
        Trainer trainer = new Trainer(1L, new TrainingType(1L, "yoga"),
                new User(1L, "Alex", "Taylor", "Alex.Taylor", "Pass123456", true));

        when(trainerDao.findById(1L)).thenReturn(Optional.of(trainer));
        when(trainerDao.findByUsername("Alex.Taylor")).thenReturn(Optional.of(trainer));
        when(trainerDao.findAll()).thenReturn(List.of(trainer));

        assertEquals(Optional.of(trainer), service.findById(1L));
        assertEquals(Optional.of(trainer), service.findByUsername(" Alex.Taylor "));
        assertEquals(List.of(trainer), service.findAll());
        assertThrows(IllegalArgumentException.class, () -> service.findById(null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void findByUsernameRejectsBlankInput(String invalidUsername) {
        assertThrows(IllegalArgumentException.class, () -> service.findByUsername(invalidUsername));
    }
}