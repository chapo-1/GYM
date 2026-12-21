package com.gym.crm.dao;

import com.gym.crm.dao.impl.InMemoryTrainingDao;
import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;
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
class InMemoryTrainingDaoTest {

    @Mock
    private InMemoryStorage storage;

    private InMemoryTrainingDao dao;

    @BeforeEach
    void setUp() {
        dao = new InMemoryTrainingDao();
        dao.setStorage(storage);
    }

    @Test
    void rejectsNullStorageAndNullTraining() {
        assertThrows(NullPointerException.class, () -> dao.setStorage(null));
        assertThrows(NullPointerException.class, () -> dao.save(null));
    }

    @Test
    void delegatesSaveAndReadsToStorage() {
        Training training = new Training(1L, 1L, 2L, "Morning Run",
                new TrainingType(1L, "fitness"), LocalDate.of(2026, 2, 1), 45);

        when(storage.saveTraining(training)).thenReturn(training);
        when(storage.findTrainingById(1L)).thenReturn(Optional.of(training));
        when(storage.findAllTrainings()).thenReturn(List.of(training));

        assertEquals(training, dao.save(training));
        assertEquals(Optional.of(training), dao.findById(1L));
        assertEquals(List.of(training), dao.findAll());
    }
}