package com.gym.crm.service;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.dao.TrainerDao;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.User;
import com.gym.crm.service.impl.TraineeServiceImpl;
import com.gym.crm.util.CredentialsGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TraineeServiceImplTest {

    @Mock
    private TraineeDao traineeDao;

    @Mock
    private TrainerDao trainerDao;

    private TraineeServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TraineeServiceImpl();
        service.setTraineeDao(traineeDao);
        service.setTrainerDao(trainerDao);
        service.setCredentialsGenerator(new CredentialsGenerator());
    }

    @Test
    void settersRejectNullDependencies() {
        assertThrows(NullPointerException.class, () -> service.setTraineeDao(null));
        assertThrows(NullPointerException.class, () -> service.setTrainerDao(null));
        assertThrows(NullPointerException.class, () -> service.setCredentialsGenerator(null));
    }

    @Test
    void createTrimsNamesGeneratesCredentialsAndActivatesUser() {
        Trainee input = new Trainee(null, LocalDate.of(1998, 6, 15), "12 Oak St",
                new User(null, "  John ", " Smith ", null, null, false));

        when(traineeDao.existsByUsername("John.Smith")).thenReturn(false);
        when(trainerDao.existsByUsername("John.Smith")).thenReturn(false);
        when(traineeDao.save(any(Trainee.class))).thenAnswer(inv -> {
            Trainee saved = new Trainee(inv.getArgument(0));
            saved.setId(1L);
            return saved;
        });

        Trainee result = service.create(input);

        ArgumentCaptor<Trainee> captor = ArgumentCaptor.forClass(Trainee.class);
        verify(traineeDao).save(captor.capture());
        Trainee persisted = captor.getValue();

        assertEquals(1L, result.getId());
        assertEquals("John", persisted.getUser().getFirstName());
        assertEquals("Smith", persisted.getUser().getLastName());
        assertEquals("John.Smith", persisted.getUser().getUsername());
        assertEquals(CredentialsGenerator.PASSWORD_LENGTH, persisted.getUser().getPassword().length());
        assertTrue(persisted.getUser().isActive());
    }

    @Test
    void createChecksCollisionsAcrossBothTraineeAndTrainerStores() {
        Trainee input = new Trainee(null, null, null,
                new User(null, "John", "Smith", null, null, true));

        when(traineeDao.existsByUsername("John.Smith")).thenReturn(true);
        when(traineeDao.existsByUsername("John.Smith1")).thenReturn(false);
        when(trainerDao.existsByUsername("John.Smith1")).thenReturn(true);
        when(traineeDao.existsByUsername("John.Smith2")).thenReturn(false);
        when(trainerDao.existsByUsername("John.Smith2")).thenReturn(false);
        when(traineeDao.save(any(Trainee.class))).thenAnswer(inv -> inv.getArgument(0));

        Trainee result = service.create(input);

        assertEquals("John.Smith2", result.getUser().getUsername());
    }

    @Test
    void createRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.create(null));
        assertThrows(IllegalArgumentException.class, () -> service.create(new Trainee(null, null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new Trainee(null, null, null, new User(null, "  ", "Smith", null, null, true))));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new Trainee(null, null, null, new User(null, "John", "", null, null, true))));
        verifyNoInteractions(traineeDao, trainerDao);
    }

    @Test
    void updatePreservesSystemManagedCredentialsAndUpdatesProfileFields() {
        Trainee existing = new Trainee(5L, LocalDate.of(1995, 1, 1), "Old Addr",
                new User(10L, "John", "Smith", "John.Smith", "OrigPass01", true));
        Trainee incoming = new Trainee(5L, LocalDate.of(1996, 2, 2), "New Addr",
                new User(999L, " Johnny ", " Smyth ", "Hacked.Name", "HackedPass", false));

        when(traineeDao.findById(5L)).thenReturn(Optional.of(existing));
        when(traineeDao.update(any(Trainee.class))).thenAnswer(inv -> Optional.of(inv.getArgument(0)));

        Trainee updated = service.update(incoming);

        assertEquals(5L, updated.getId());
        assertEquals(LocalDate.of(1996, 2, 2), updated.getDateOfBirth());
        assertEquals("New Addr", updated.getAddress());
        assertEquals(10L, updated.getUser().getId());
        assertEquals("Johnny", updated.getUser().getFirstName());
        assertEquals("Smyth", updated.getUser().getLastName());
        assertEquals("John.Smith", updated.getUser().getUsername());
        assertEquals("OrigPass01", updated.getUser().getPassword());
        assertFalse(updated.getUser().isActive());
    }

    @Test
    void updateRejectsNullIdOrMissingTrainee() {
        Trainee noId = new Trainee(null, null, "Addr",
                new User(null, "John", "Smith", null, null, true));
        assertThrows(IllegalArgumentException.class, () -> service.update(noId));

        Trainee missing = new Trainee(99L, null, "Addr",
                new User(null, "John", "Smith", null, null, true));
        when(traineeDao.findById(99L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.update(missing));

        when(traineeDao.findById(99L)).thenReturn(Optional.of(missing));
        when(traineeDao.update(any(Trainee.class))).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.update(missing));
    }

    @Test
    void deleteByIdHandlesExistingMissingAndNullId() {
        assertThrows(IllegalArgumentException.class, () -> service.deleteById(null));

        when(traineeDao.deleteById(1L)).thenReturn(true);
        assertDoesNotThrow(() -> service.deleteById(1L));
        verify(traineeDao).deleteById(1L);

        when(traineeDao.deleteById(99L)).thenReturn(false);
        assertThrows(EntityNotFoundException.class, () -> service.deleteById(99L));
    }

    @Test
    void selectOperationsDelegateAndValidateArguments() {
        Trainee trainee = new Trainee(1L, null, "Addr",
                new User(1L, "John", "Smith", "John.Smith", "Pass123456", true));

        when(traineeDao.findById(1L)).thenReturn(Optional.of(trainee));
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(trainee));
        when(traineeDao.findAll()).thenReturn(List.of(trainee));

        assertEquals(Optional.of(trainee), service.findById(1L));
        assertEquals(Optional.of(trainee), service.findByUsername("  John.Smith  "));
        assertEquals(List.of(trainee), service.findAll());
        assertThrows(IllegalArgumentException.class, () -> service.findById(null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void findByUsernameRejectsBlankInput(String invalidUsername) {
        assertThrows(IllegalArgumentException.class, () -> service.findByUsername(invalidUsername));
    }
}