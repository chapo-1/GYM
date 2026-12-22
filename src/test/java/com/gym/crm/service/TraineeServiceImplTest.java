package com.gym.crm.service;

import com.gym.crm.dao.TraineeDao;
import com.gym.crm.dao.TrainerDao;
import com.gym.crm.dao.UserDao;
import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.service.impl.TraineeServiceImpl;
import com.gym.crm.util.CredentialsGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TraineeServiceImplTest {

    @Mock
    private TraineeDao traineeDao;

    @Mock
    private TrainerDao trainerDao;

    @Mock
    private UserDao userDao;

    private TraineeServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TraineeServiceImpl();
        service.setTraineeDao(traineeDao);
        service.setTrainerDao(trainerDao);
        service.setUserDao(userDao);
        service.setCredentialsGenerator(new CredentialsGenerator());
    }

    @Test
    void settersRejectNullDependencies() {
        assertThrows(NullPointerException.class, () -> service.setTraineeDao(null));
        assertThrows(NullPointerException.class, () -> service.setTrainerDao(null));
        assertThrows(NullPointerException.class, () -> service.setUserDao(null));
        assertThrows(NullPointerException.class, () -> service.setCredentialsGenerator(null));
    }

    @Test
    void createTrimsFieldsNormalizesBlankAddressGeneratesCredentialsAndActivatesUser() {
        Trainee input = new Trainee(
                LocalDate.of(1998, 6, 15),
                "  12 Oak St  ",
                new User("  John ", " Smith ", null, null, Boolean.FALSE)
        );

        when(userDao.existsByUsername("John.Smith")).thenReturn(false);
        when(traineeDao.save(any(Trainee.class))).thenAnswer(inv -> inv.getArgument(0));

        Trainee result = service.create(input);

        ArgumentCaptor<Trainee> captor = ArgumentCaptor.forClass(Trainee.class);
        verify(traineeDao).save(captor.capture());
        Trainee persisted = captor.getValue();

        assertEquals("John", persisted.getUser().getFirstName());
        assertEquals("Smith", persisted.getUser().getLastName());
        assertEquals("John.Smith", persisted.getUser().getUsername());
        assertEquals(CredentialsGenerator.PASSWORD_LENGTH, persisted.getUser().getPassword().length());
        assertEquals(Boolean.TRUE, persisted.getUser().getActive());
        assertEquals("12 Oak St", result.getAddress());
    }

    @Test
    void createHandlesUsernameCollisionAndBlankAddress() {
        Trainee input = new Trainee(null, "   ", new User("John", "Smith", null, null, Boolean.TRUE));

        when(userDao.existsByUsername("John.Smith")).thenReturn(true);
        when(userDao.existsByUsername("John.Smith1")).thenReturn(false);
        when(traineeDao.save(any(Trainee.class))).thenAnswer(inv -> inv.getArgument(0));

        Trainee result = service.create(input);

        assertEquals("John.Smith1", result.getUser().getUsername());
        assertNull(result.getAddress());
    }

    @Test
    void createRejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> service.create(null));
        assertThrows(IllegalArgumentException.class, () -> service.create(new Trainee(null, null, null)));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new Trainee(null, null, new User("  ", "Smith", null, null, Boolean.TRUE))));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new Trainee(null, null, new User("John", "", null, null, Boolean.TRUE))));
        verifyNoInteractions(traineeDao, userDao);
    }

    @Test
    void authenticateValidatesCredentialsAndRejectsBlankOrMismatched() {
        Trainee existing = sampleTrainee("John.Smith", "Pass123456", true);
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(existing));
        when(traineeDao.findByUsername("Missing.User")).thenReturn(Optional.empty());

        assertTrue(service.authenticate("  John.Smith ", "Pass123456"));
        assertFalse(service.authenticate("John.Smith", "WrongPass!"));
        assertFalse(service.authenticate("Missing.User", "Pass123456"));
        assertFalse(service.authenticate(null, "Pass123456"));
        assertFalse(service.authenticate("  ", "Pass123456"));
        assertFalse(service.authenticate("John.Smith", null));
        assertFalse(service.authenticate("John.Smith", ""));
    }

    @Test
    void findByUsernameReturnsProfileWhenAuthenticatedAndThrowsOtherwise() {
        Trainee existing = sampleTrainee("John.Smith", "Pass123456", true);
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(existing));

        assertSame(existing, service.findByUsername(" John.Smith ", "Pass123456"));
        assertThrows(AuthenticationException.class, () -> service.findByUsername("John.Smith", "WrongPass"));
        assertThrows(AuthenticationException.class, () -> service.findByUsername(" ", "Pass123456"));
        assertThrows(AuthenticationException.class, () -> service.findByUsername("John.Smith", ""));

        when(traineeDao.findByUsername("Unknown")).thenReturn(Optional.empty());
        assertThrows(AuthenticationException.class, () -> service.findByUsername("Unknown", "Pass123456"));
    }

    @Test
    void changePasswordUpdatesPasswordAndRejectsInvalidNewPassword() {
        Trainee existing = sampleTrainee("John.Smith", "OldPass123", true);
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(existing));
        when(traineeDao.update(existing)).thenReturn(Optional.of(existing));

        service.changePassword("John.Smith", "OldPass123", "NewPass456");

        assertEquals("NewPass456", existing.getUser().getPassword());
        verify(traineeDao).update(existing);

        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("John.Smith", "NewPass456", "  "));
        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("John.Smith", "NewPass456", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("John.Smith", "NewPass456", "NewPass456"));
    }

    @Test
    void updateModifiesAllowedFieldsPreservesCredentialsAndRejectsInvalidInput() {
        Trainee existing = sampleTrainee("John.Smith", "OrigPass01", true);
        Trainee incoming = new Trainee(
                LocalDate.of(1996, 2, 2),
                "  New Addr  ",
                new User(" Johnny ", " Smyth ", "Hacked", "HackedPass", Boolean.FALSE)
        );

        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(existing));
        when(traineeDao.update(existing)).thenReturn(Optional.of(existing));

        Trainee updated = service.update("John.Smith", "OrigPass01", incoming);

        assertEquals("Johnny", updated.getUser().getFirstName());
        assertEquals("Smyth", updated.getUser().getLastName());
        assertEquals("John.Smith", updated.getUser().getUsername());
        assertEquals("OrigPass01", updated.getUser().getPassword());
        assertEquals(Boolean.FALSE, updated.getUser().getActive());
        assertEquals(LocalDate.of(1996, 2, 2), updated.getDateOfBirth());
        assertEquals("New Addr", updated.getAddress());

        Trainee nullActive = new Trainee(null, null, new User("A", "B", null, null, null));
        assertThrows(IllegalArgumentException.class, () -> service.update("John.Smith", "OrigPass01", nullActive));

        when(traineeDao.update(existing)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.update("John.Smith", "OrigPass01", incoming));
    }

    @Test
    void activateAndDeactivateAreNonIdempotent() {
        Trainee existing = sampleTrainee("John.Smith", "Pass123456", true);
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(existing));
        when(traineeDao.update(existing)).thenReturn(Optional.of(existing));

        assertThrows(IllegalStateException.class, () -> service.activate("John.Smith", "Pass123456"));

        Trainee deactivated = service.deactivate("John.Smith", "Pass123456");
        assertEquals(Boolean.FALSE, deactivated.getUser().getActive());

        assertThrows(IllegalStateException.class, () -> service.deactivate("John.Smith", "Pass123456"));

        Trainee reactivated = service.activate("John.Smith", "Pass123456");
        assertEquals(Boolean.TRUE, reactivated.getUser().getActive());

        when(traineeDao.update(existing)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.deactivate("John.Smith", "Pass123456"));
    }

    @Test
    void deleteByUsernameDeletesAuthenticatedTraineeAndThrowsIfDisappeared() {
        Trainee existing = sampleTrainee("John.Smith", "Pass123456", true);
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(existing));
        when(traineeDao.deleteByUsername("John.Smith")).thenReturn(true);

        assertDoesNotThrow(() -> service.deleteByUsername("John.Smith", "Pass123456"));
        verify(traineeDao).deleteByUsername("John.Smith");

        when(traineeDao.deleteByUsername("John.Smith")).thenReturn(false);
        assertThrows(EntityNotFoundException.class, () -> service.deleteByUsername("John.Smith", "Pass123456"));
    }

    @Test
    void getUnassignedActiveTrainersAuthenticatesAndDelegates() {
        Trainee existing = sampleTrainee("John.Smith", "Pass123456", true);
        Trainer trainer = sampleTrainer("Alex.Taylor", true);
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(existing));
        when(trainerDao.findUnassignedActiveByTraineeUsername("John.Smith")).thenReturn(List.of(trainer));

        List<Trainer> result = service.getUnassignedActiveTrainers("John.Smith", "Pass123456");

        assertEquals(List.of(trainer), result);
    }

    @Test
    void updateTrainersListAssignsActiveTrainersAndSupportsClearingList() {
        Trainee existing = sampleTrainee("John.Smith", "Pass123456", true);
        Trainer trainer1 = sampleTrainer("Alex.Taylor", true);
        Trainer trainer2 = sampleTrainer("Maya.Brooks", true);

        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(existing));
        when(trainerDao.findByUsernames(Set.of("Alex.Taylor", "Maya.Brooks")))
                .thenReturn(List.of(trainer1, trainer2));
        when(traineeDao.update(existing)).thenReturn(Optional.of(existing));

        Trainee updated = service.updateTrainersList(
                "John.Smith", "Pass123456", List.of(" Alex.Taylor ", "Maya.Brooks", "Alex.Taylor"));

        assertEquals(2, updated.getTrainers().size());
        assertTrue(updated.getTrainers().contains(trainer1));
        assertTrue(updated.getTrainers().contains(trainer2));

        Trainee cleared = service.updateTrainersList("John.Smith", "Pass123456", List.of());
        assertTrue(cleared.getTrainers().isEmpty());
    }

    @Test
    void updateTrainersListRejectsNullBlankMissingInactiveOrDisappearedTrainee() {
        Trainee existing = sampleTrainee("John.Smith", "Pass123456", true);
        Trainer inactiveTrainer = sampleTrainer("Lazy.Coach", false);
        when(traineeDao.findByUsername("John.Smith")).thenReturn(Optional.of(existing));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateTrainersList("John.Smith", "Pass123456", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateTrainersList("John.Smith", "Pass123456", Arrays.asList("Alex.Taylor", "  ")));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateTrainersList("John.Smith", "Pass123456", Arrays.asList((String) null)));

        when(trainerDao.findByUsernames(Set.of("Missing.Trainer"))).thenReturn(List.of());
        assertThrows(EntityNotFoundException.class,
                () -> service.updateTrainersList("John.Smith", "Pass123456", List.of("Missing.Trainer")));

        when(trainerDao.findByUsernames(Set.of("Lazy.Coach"))).thenReturn(List.of(inactiveTrainer));
        assertThrows(IllegalArgumentException.class,
                () -> service.updateTrainersList("John.Smith", "Pass123456", List.of("Lazy.Coach")));

        when(traineeDao.update(existing)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class,
                () -> service.updateTrainersList("John.Smith", "Pass123456", List.of()));
    }

    private static Trainee sampleTrainee(String username, String password, boolean active) {
        return new Trainee(
                LocalDate.of(1995, 1, 1),
                "Old Addr",
                new User("John", "Smith", username, password, active)
        );
    }

    private static Trainer sampleTrainer(String username, boolean active) {
        return new Trainer(
                new TrainingType(1L, "yoga"),
                new User("Coach", "One", username, "TrainerPass", active)
        );
    }
}