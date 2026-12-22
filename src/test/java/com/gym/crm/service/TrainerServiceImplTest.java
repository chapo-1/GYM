package com.gym.crm.service;

import com.gym.crm.dao.TrainerDao;
import com.gym.crm.dao.TrainingTypeDao;
import com.gym.crm.dao.UserDao;
import com.gym.crm.exception.AuthenticationException;
import com.gym.crm.exception.EntityNotFoundException;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.service.impl.TrainerServiceImpl;
import com.gym.crm.util.CredentialsGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainerServiceImplTest {

    @Mock
    private TrainerDao trainerDao;

    @Mock
    private TrainingTypeDao trainingTypeDao;

    @Mock
    private UserDao userDao;

    private TrainerServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainerServiceImpl();
        service.setTrainerDao(trainerDao);
        service.setTrainingTypeDao(trainingTypeDao);
        service.setUserDao(userDao);
        service.setCredentialsGenerator(new CredentialsGenerator());
    }

    @Test
    void settersRejectNullDependencies() {
        assertThrows(NullPointerException.class, () -> service.setTrainerDao(null));
        assertThrows(NullPointerException.class, () -> service.setTrainingTypeDao(null));
        assertThrows(NullPointerException.class, () -> service.setUserDao(null));
        assertThrows(NullPointerException.class, () -> service.setCredentialsGenerator(null));
    }

    @Test
    void createResolvesSpecializationByIdAndGeneratesUniqueCredentials() {
        TrainingType managedYoga = new TrainingType(1L, "yoga");
        Trainer input = new Trainer(
                new TrainingType(1L, null),
                new User(" Alex ", " Taylor ", null, null, Boolean.FALSE)
        );

        when(trainingTypeDao.findById(1L)).thenReturn(Optional.of(managedYoga));
        when(userDao.existsByUsername("Alex.Taylor")).thenReturn(true);
        when(userDao.existsByUsername("Alex.Taylor1")).thenReturn(false);
        when(trainerDao.save(any(Trainer.class))).thenAnswer(inv -> inv.getArgument(0));

        Trainer result = service.create(input);

        assertSame(managedYoga, result.getSpecialization());
        assertEquals("Alex", result.getUser().getFirstName());
        assertEquals("Taylor", result.getUser().getLastName());
        assertEquals("Alex.Taylor1", result.getUser().getUsername());
        assertEquals(CredentialsGenerator.PASSWORD_LENGTH, result.getUser().getPassword().length());
        assertEquals(Boolean.TRUE, result.getUser().getActive());
    }

    @Test
    void createResolvesSpecializationByName() {
        TrainingType managedFitness = new TrainingType(2L, "fitness");
        Trainer input = new Trainer(
                new TrainingType(null, "  fitness  "),
                new User("Liam", "Stone", null, null, Boolean.TRUE)
        );

        when(trainingTypeDao.findByName("fitness")).thenReturn(Optional.of(managedFitness));
        when(userDao.existsByUsername("Liam.Stone")).thenReturn(false);
        when(trainerDao.save(any(Trainer.class))).thenAnswer(inv -> inv.getArgument(0));

        Trainer result = service.create(input);

        assertSame(managedFitness, result.getSpecialization());
        assertEquals("Liam.Stone", result.getUser().getUsername());
    }

    @Test
    void createRejectsInvalidInputOrUnknownSpecialization() {
        TrainingType yoga = new TrainingType(1L, "yoga");
        User validUser = new User("Alex", "Taylor", null, null, Boolean.TRUE);

        assertThrows(IllegalArgumentException.class, () -> service.create(null));
        assertThrows(IllegalArgumentException.class, () -> service.create(new Trainer(yoga, null)));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new Trainer(yoga, new User("", "Taylor", null, null, Boolean.TRUE))));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new Trainer(yoga, new User("Alex", "  ", null, null, Boolean.TRUE))));
        assertThrows(IllegalArgumentException.class, () -> service.create(new Trainer(null, validUser)));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                new Trainer(new TrainingType(null, "  "), validUser)));

        when(trainingTypeDao.findById(99L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.create(
                new Trainer(new TrainingType(99L, null), validUser)));

        when(trainingTypeDao.findByName("boxing")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.create(
                new Trainer(new TrainingType(null, "boxing"), validUser)));

        verifyNoInteractions(trainerDao, userDao);
    }

    @Test
    void authenticateValidatesCredentialsAndRejectsBlankOrMismatched() {
        Trainer existing = sampleTrainer("Alex.Taylor", "Pass123456", true);
        when(trainerDao.findByUsername("Alex.Taylor")).thenReturn(Optional.of(existing));
        when(trainerDao.findByUsername("Missing")).thenReturn(Optional.empty());

        assertTrue(service.authenticate(" Alex.Taylor ", "Pass123456"));
        assertFalse(service.authenticate("Alex.Taylor", "WrongPass"));
        assertFalse(service.authenticate("Missing", "Pass123456"));
        assertFalse(service.authenticate(null, "Pass123456"));
        assertFalse(service.authenticate("  ", "Pass123456"));
        assertFalse(service.authenticate("Alex.Taylor", null));
        assertFalse(service.authenticate("Alex.Taylor", ""));
    }

    @Test
    void findByUsernameReturnsProfileWhenAuthenticatedAndThrowsOtherwise() {
        Trainer existing = sampleTrainer("Alex.Taylor", "Pass123456", true);
        when(trainerDao.findByUsername("Alex.Taylor")).thenReturn(Optional.of(existing));

        assertSame(existing, service.findByUsername(" Alex.Taylor ", "Pass123456"));
        assertThrows(AuthenticationException.class, () -> service.findByUsername("Alex.Taylor", "BadPass"));
        assertThrows(AuthenticationException.class, () -> service.findByUsername(" ", "Pass123456"));
        assertThrows(AuthenticationException.class, () -> service.findByUsername("Alex.Taylor", ""));

        when(trainerDao.findByUsername("Unknown")).thenReturn(Optional.empty());
        assertThrows(AuthenticationException.class, () -> service.findByUsername("Unknown", "Pass123456"));
    }

    @Test
    void changePasswordUpdatesPasswordAndRejectsInvalidNewPassword() {
        Trainer existing = sampleTrainer("Alex.Taylor", "OldPass123", true);
        when(trainerDao.findByUsername("Alex.Taylor")).thenReturn(Optional.of(existing));
        when(trainerDao.update(existing)).thenReturn(Optional.of(existing));

        service.changePassword("Alex.Taylor", "OldPass123", "NewPass456");

        assertEquals("NewPass456", existing.getUser().getPassword());
        verify(trainerDao).update(existing);

        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("Alex.Taylor", "NewPass456", " "));
        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("Alex.Taylor", "NewPass456", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword("Alex.Taylor", "NewPass456", "NewPass456"));
    }

    @Test
    void updatePreservesCredentialsAndReadOnlySpecialization() {
        Trainer existing = sampleTrainer("Alex.Taylor", "OrigPass99", true);
        Trainer incoming = new Trainer(
                new TrainingType(2L, "fitness"),
                new User(" Alexander ", " Taylor-New ", "Changed", "ChangedPass", Boolean.FALSE)
        );

        when(trainerDao.findByUsername("Alex.Taylor")).thenReturn(Optional.of(existing));
        when(trainerDao.update(existing)).thenReturn(Optional.of(existing));

        Trainer updated = service.update("Alex.Taylor", "OrigPass99", incoming);

        assertEquals("yoga", updated.getSpecialization().getTrainingTypeName());
        assertEquals("Alexander", updated.getUser().getFirstName());
        assertEquals("Taylor-New", updated.getUser().getLastName());
        assertEquals("Alex.Taylor", updated.getUser().getUsername());
        assertEquals("OrigPass99", updated.getUser().getPassword());
        assertEquals(Boolean.FALSE, updated.getUser().getActive());

        Trainer nullActive = new Trainer(null, new User("Alex", "Taylor", null, null, null));
        assertThrows(IllegalArgumentException.class, () -> service.update("Alex.Taylor", "OrigPass99", nullActive));

        when(trainerDao.update(existing)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.update("Alex.Taylor", "OrigPass99", incoming));
    }

    @Test
    void activateAndDeactivateAreNonIdempotent() {
        Trainer existing = sampleTrainer("Alex.Taylor", "Pass123456", true);
        when(trainerDao.findByUsername("Alex.Taylor")).thenReturn(Optional.of(existing));
        when(trainerDao.update(existing)).thenReturn(Optional.of(existing));

        assertThrows(IllegalStateException.class, () -> service.activate("Alex.Taylor", "Pass123456"));

        Trainer deactivated = service.deactivate("Alex.Taylor", "Pass123456");
        assertEquals(Boolean.FALSE, deactivated.getUser().getActive());

        assertThrows(IllegalStateException.class, () -> service.deactivate("Alex.Taylor", "Pass123456"));

        Trainer reactivated = service.activate("Alex.Taylor", "Pass123456");
        assertEquals(Boolean.TRUE, reactivated.getUser().getActive());

        when(trainerDao.update(existing)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.deactivate("Alex.Taylor", "Pass123456"));
    }

    private static Trainer sampleTrainer(String username, String password, boolean active) {
        return new Trainer(
                new TrainingType(1L, "yoga"),
                new User("Alex", "Taylor", username, password, active)
        );
    }
}