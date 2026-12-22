package com.gym.crm.storage;

import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryStorageTest {

    private InMemoryStorage storage;

    @BeforeEach
    void setUp() {
        storage = new InMemoryStorage();
        storage.setTraineeStorage(new ConcurrentHashMap<>());
        storage.setTrainerStorage(new ConcurrentHashMap<>());
        storage.setTrainingStorage(new ConcurrentHashMap<>());
    }

    @Test
    void settersAndSaveRejectNullArguments() {
        assertThrows(NullPointerException.class, () -> storage.setTraineeStorage(null));
        assertThrows(NullPointerException.class, () -> storage.setTrainerStorage(null));
        assertThrows(NullPointerException.class, () -> storage.setTrainingStorage(null));
        assertThrows(NullPointerException.class, () -> storage.initialize(null));
        assertThrows(NullPointerException.class, () -> storage.saveTrainee(null));
        assertThrows(NullPointerException.class, () -> storage.updateTrainee(null));
        assertThrows(NullPointerException.class, () -> storage.saveTrainer(null));
        assertThrows(NullPointerException.class, () -> storage.updateTrainer(null));
        assertThrows(NullPointerException.class, () -> storage.saveTraining(null));
    }

    @Test
    void initializeLoadsDataAdvancesIdCountersAndIsIdempotent() {
        Trainee seedTrainee = new Trainee(5L, LocalDate.of(1995, 1, 1), "Addr",
                new User(10L, "John", "Smith", "John.Smith", "Pass123456", true));
        Trainer seedTrainer = new Trainer(7L, new TrainingType(1L, "yoga"),
                new User(20L, "Alex", "Ray", "Alex.Ray", "Pass654321", true));
        Training seedTraining = new Training(9L, 5L, 7L, "Yoga",
                new TrainingType(1L, "yoga"), LocalDate.of(2026, 1, 1), 60);

        storage.initialize(new InitialStorageData(
                List.of(seedTrainee), List.of(seedTrainer), List.of(seedTraining)));

        storage.initialize(new InitialStorageData(List.of(), List.of(), List.of()));

        assertEquals(1, storage.findAllTrainees().size());
        assertEquals(1, storage.findAllTrainers().size());
        assertEquals(1, storage.findAllTrainings().size());

        Trainee nextTrainee = storage.saveTrainee(new Trainee(null, null, "New",
                new User(null, "Bob", "Lee", "Bob.Lee", "Abcd123456", true)));
        Trainer nextTrainer = storage.saveTrainer(new Trainer(null, new TrainingType(2L, "fitness"),
                new User(null, "Eva", "Kim", "Eva.Kim", "Efgh123456", true)));
        Training nextTraining = storage.saveTraining(new Training(null, 5L, 7L, "HIIT",
                new TrainingType(2L, "fitness"), LocalDate.of(2026, 2, 1), 45));

        assertEquals(6L, nextTrainee.getId());
        assertEquals(21L, nextTrainee.getUser().getId());
        assertEquals(8L, nextTrainer.getId());
        assertEquals(22L, nextTrainer.getUser().getId());
        assertEquals(10L, nextTraining.getId());
    }

    @Test
    void traineeCrudAndDefensiveCopyingWorkCorrectly() {
        Trainee input = new Trainee(null, LocalDate.of(1999, 5, 5), "Old Addr",
                new User(null, "Mia", "Hall", "Mia.Hall", "Secret1234", true));

        Trainee saved = storage.saveTrainee(input);
        assertEquals(1L, saved.getId());
        assertEquals(1L, saved.getUser().getId());

        saved.setAddress("Hacked Addr");
        saved.getUser().setFirstName("Hacked");
        Trainee fetched = storage.findTraineeById(1L).orElseThrow();
        assertEquals("Old Addr", fetched.getAddress());
        assertEquals("Mia", fetched.getUser().getFirstName());

        fetched.setAddress("Updated Addr");
        Optional<Trainee> updated = storage.updateTrainee(fetched);
        assertTrue(updated.isPresent());
        assertEquals("Updated Addr", updated.get().getAddress());
        assertTrue(storage.updateTrainee(new Trainee(999L, null, "Ghost", null)).isEmpty());
        assertTrue(storage.updateTrainee(new Trainee(null, null, "NoId", null)).isEmpty());

        assertTrue(storage.findTraineeById(null).isEmpty());
        assertTrue(storage.findTraineeById(999L).isEmpty());
        assertFalse(storage.deleteTraineeById(null));
        assertFalse(storage.deleteTraineeById(999L));

        assertTrue(storage.deleteTraineeById(1L));
        assertTrue(storage.findTraineeById(1L).isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> storage.findAllTrainees().add(input));
    }

    @Test
    void trainerCrudAndDefensiveCopyingWorkCorrectly() {
        Trainer saved = storage.saveTrainer(new Trainer(null, new TrainingType(1L, "fitness"),
                new User(50L, "Sam", "West", "Sam.West", "Secret1234", true)));

        assertEquals(1L, saved.getId());
        assertEquals(50L, saved.getUser().getId());

        saved.getSpecialization().setTrainingTypeName("Tampered");
        Trainer fetched = storage.findTrainerById(1L).orElseThrow();
        assertEquals("fitness", fetched.getSpecialization().getTrainingTypeName());

        fetched.setSpecialization(new TrainingType(2L, "yoga"));
        Optional<Trainer> updated = storage.updateTrainer(fetched);
        assertTrue(updated.isPresent());
        assertEquals("yoga", updated.get().getSpecialization().getTrainingTypeName());

        assertTrue(storage.updateTrainer(new Trainer(999L, null, null)).isEmpty());
        assertTrue(storage.updateTrainer(new Trainer(null, null, null)).isEmpty());
        assertTrue(storage.findTrainerById(null).isEmpty());
        assertTrue(storage.findTrainerById(999L).isEmpty());
        assertEquals(1, storage.findAllTrainers().size());
    }

    @Test
    void trainingSaveAndReadWithDefensiveCopyWorkCorrectly() {
        Training saved = storage.saveTraining(new Training(null, 1L, 2L, "Stretch",
                new TrainingType(3L, "stretching"), LocalDate.of(2026, 3, 1), 30));

        assertEquals(1L, saved.getId());
        saved.setTrainingName("Tampered");

        Training fetched = storage.findTrainingById(1L).orElseThrow();
        assertEquals("Stretch", fetched.getTrainingName());
        assertTrue(storage.findTrainingById(null).isEmpty());
        assertTrue(storage.findTrainingById(999L).isEmpty());
        assertEquals(1, storage.findAllTrainings().size());
    }

    @Test
    void findByUsernameMatchesCaseInsensitivelyAndReturnsDefensiveCopies() {
        storage.saveTrainee(new Trainee(null, null, "NoUser", null));
        storage.saveTrainee(new Trainee(null, null, "Addr",
                new User(null, "John", "Smith", "John.Smith", "Pass123456", true)));
        storage.saveTrainer(new Trainer(null, new TrainingType(1L, "yoga"), null));
        storage.saveTrainer(new Trainer(null, new TrainingType(1L, "yoga"),
                new User(null, "Alex", "Taylor", "Alex.Taylor", "Pass654321", true)));

        Trainee foundTrainee = storage.findTraineeByUsername("john.smith").orElseThrow();
        foundTrainee.getUser().setFirstName("Tampered");
        assertEquals("John", storage.findTraineeByUsername("JOHN.SMITH").orElseThrow().getUser().getFirstName());

        Trainer foundTrainer = storage.findTrainerByUsername("alex.taylor").orElseThrow();
        foundTrainer.getUser().setFirstName("Tampered");
        assertEquals("Alex", storage.findTrainerByUsername("ALEX.TAYLOR").orElseThrow().getUser().getFirstName());

        assertTrue(storage.findTraineeByUsername(null).isEmpty());
        assertTrue(storage.findTraineeByUsername("   ").isEmpty());
        assertTrue(storage.findTraineeByUsername("Unknown.User").isEmpty());
        assertTrue(storage.findTrainerByUsername(null).isEmpty());
        assertTrue(storage.findTrainerByUsername("   ").isEmpty());
        assertTrue(storage.findTrainerByUsername("Unknown.User").isEmpty());
    }
}