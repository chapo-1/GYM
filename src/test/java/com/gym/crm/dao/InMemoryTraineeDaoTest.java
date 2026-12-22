package com.gym.crm.dao;

import com.gym.crm.dao.impl.InMemoryTraineeDao;
import com.gym.crm.model.Trainee;
import com.gym.crm.model.User;
import com.gym.crm.storage.InMemoryStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InMemoryTraineeDaoTest {

    @Mock
    private InMemoryStorage storage;

    private InMemoryTraineeDao dao;

    @BeforeEach
    void setUp() {
        dao = new InMemoryTraineeDao();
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
        Trainee trainee = new Trainee(1L, LocalDate.of(1995, 1, 1), "Addr",
                new User(1L, "John", "Smith", "John.Smith", "Pass123456", true));

        when(storage.saveTrainee(trainee)).thenReturn(trainee);
        when(storage.updateTrainee(trainee)).thenReturn(Optional.of(trainee));
        when(storage.deleteTraineeById(1L)).thenReturn(true);
        when(storage.findTraineeById(1L)).thenReturn(Optional.of(trainee));
        when(storage.findAllTrainees()).thenReturn(List.of(trainee));

        assertEquals(trainee, dao.save(trainee));
        assertEquals(Optional.of(trainee), dao.update(trainee));
        assertTrue(dao.deleteById(1L));
        assertEquals(Optional.of(trainee), dao.findById(1L));
        assertEquals(List.of(trainee), dao.findAll());
    }

    @Test
    void findAndExistsByUsernameDelegateToStorageAndHandleBlanks() {
        Trainee john = new Trainee(2L, null, null,
                new User(2L, "John", "Smith", "John.Smith", "Pass123456", true));

        when(storage.findTraineeByUsername("john.smith")).thenReturn(Optional.of(john));
        when(storage.findTraineeByUsername("Unknown.User")).thenReturn(Optional.empty());

        assertEquals(Optional.of(john), dao.findByUsername("john.smith"));
        assertTrue(dao.existsByUsername("john.smith"));
        assertFalse(dao.existsByUsername("Unknown.User"));

        assertTrue(dao.findByUsername(null).isEmpty());
        assertTrue(dao.findByUsername("   ").isEmpty());
        assertFalse(dao.existsByUsername(""));
        verify(storage, never()).findAllTrainees();
    }
}