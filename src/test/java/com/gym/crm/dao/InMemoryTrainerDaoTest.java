package com.gym.crm.dao;

import com.gym.crm.dao.impl.InMemoryTrainerDao;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.TrainingType;
import com.gym.crm.model.User;
import com.gym.crm.storage.InMemoryStorage;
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
class InMemoryTrainerDaoTest {

    @Mock
    private InMemoryStorage storage;

    private InMemoryTrainerDao dao;

    @BeforeEach
    void setUp() {
        dao = new InMemoryTrainerDao();
        dao.setStorage(storage);
    }

    @Test
    void rejectsNullStorageAndNullEntityArguments() {
        assertThrows(NullPointerException.class, () -> dao.setStorage(null));
        assertThrows(NullPointerException.class, () -> dao.save(null));
        assertThrows(NullPointerException.class, () -> dao.update(null));
    }

    @Test
    void delegatesCrudOperationsToStorage() {
        Trainer trainer = new Trainer(1L, new TrainingType(1L, "yoga"),
                new User(1L, "Alex", "Taylor", "Alex.Taylor", "Pass123456", true));

        when(storage.saveTrainer(trainer)).thenReturn(trainer);
        when(storage.updateTrainer(trainer)).thenReturn(Optional.of(trainer));
        when(storage.findTrainerById(1L)).thenReturn(Optional.of(trainer));
        when(storage.findAllTrainers()).thenReturn(List.of(trainer));

        assertEquals(trainer, dao.save(trainer));
        assertEquals(Optional.of(trainer), dao.update(trainer));
        assertEquals(Optional.of(trainer), dao.findById(1L));
        assertEquals(List.of(trainer), dao.findAll());
    }

    @Test
    void findAndExistsByUsernameDelegateToStorageAndHandleBlanks() {
        Trainer alex = new Trainer(2L, new TrainingType(1L, "yoga"),
                new User(2L, "Alex", "Taylor", "Alex.Taylor", "Pass123456", true));

        when(storage.findTrainerByUsername("alex.taylor")).thenReturn(Optional.of(alex));
        when(storage.findTrainerByUsername("Nobody.Here")).thenReturn(Optional.empty());

        assertEquals(Optional.of(alex), dao.findByUsername("alex.taylor"));
        assertTrue(dao.existsByUsername("alex.taylor"));
        assertFalse(dao.existsByUsername("Nobody.Here"));

        assertTrue(dao.findByUsername(null).isEmpty());
        assertTrue(dao.findByUsername("  ").isEmpty());
        assertFalse(dao.existsByUsername(null));
        verify(storage, never()).findAllTrainers();
    }
}