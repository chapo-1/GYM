package com.gym.crm.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DomainModelTest {

    @Test
    void userToStringMasksPassword() {
        User user = new User(1L, "John", "Smith", "John.Smith", "SuperSecret1", true);

        String text = user.toString();

        assertTrue(text.contains("John.Smith"));
        assertTrue(text.contains("[PROTECTED]"));
        assertFalse(text.contains("SuperSecret1"));
    }

    @Test
    void copyConstructorsCreateIndependentDeepCopies() {
        TrainingType type = new TrainingType(1L, "fitness");
        User user = new User(10L, "Jane", "Doe", "Jane.Doe", "Pass123456", true);
        Trainee trainee = new Trainee(2L, LocalDate.of(1996, 3, 15), "10 Main St", user);
        Trainer trainer = new Trainer(3L, type, user);
        Training training = new Training(4L, 2L, 3L, "Cardio", type, LocalDate.of(2026, 2, 10), 45);

        Trainee traineeCopy = new Trainee(trainee);
        Trainer trainerCopy = new Trainer(trainer);
        Training trainingCopy = new Training(training);

        assertEquals(trainee, traineeCopy);
        assertEquals(trainee.hashCode(), traineeCopy.hashCode());
        assertEquals(trainer, trainerCopy);
        assertEquals(trainer.hashCode(), trainerCopy.hashCode());
        assertEquals(training, trainingCopy);
        assertEquals(training.hashCode(), trainingCopy.hashCode());

        traineeCopy.getUser().setFirstName("Modified");
        trainerCopy.getSpecialization().setTrainingTypeName("yoga");
        trainingCopy.getTrainingType().setTrainingTypeName("Zumba");

        assertEquals("Jane", trainee.getUser().getFirstName());
        assertEquals("fitness", trainer.getSpecialization().getTrainingTypeName());
        assertEquals("fitness", training.getTrainingType().getTrainingTypeName());
    }

    @Test
    void copyConstructorsHandleNullSafely() {
        assertNull(new TrainingType((TrainingType) null).getId());
        assertNull(new User((User) null).getUsername());
        assertNull(new Trainee((Trainee) null).getUser());
        assertNull(new Trainer((Trainer) null).getSpecialization());
        assertNull(new Training((Training) null).getTrainingType());

        Trainee traineeWithNullUser = new Trainee(1L, null, null, null);
        assertNull(new Trainee(traineeWithNullUser).getUser());

        Trainer trainerWithNullRefs = new Trainer(1L, null, null);
        assertNull(new Trainer(trainerWithNullRefs).getUser());
        assertNull(new Trainer(trainerWithNullRefs).getSpecialization());

        Training trainingWithNullType = new Training(1L, 1L, 1L, "Run", null, LocalDate.now(), 30);
        assertNull(new Training(trainingWithNullType).getTrainingType());
    }

    @Test
    void equalsAndHashCodeCoverInequalityAndDifferentTypes() {
        TrainingType t1 = new TrainingType(1L, "yoga");
        TrainingType t2 = new TrainingType(2L, "fitness");
        assertEquals(t1, t1);
        assertNotEquals(t1, t2);
        assertNotEquals(t1, null);
        assertNotEquals(t1, "yoga");

        User u1 = new User(1L, "A", "B", "A.B", "1234567890", true);
        User u2 = new User(1L, "A", "B", "A.B", "1234567890", false);
        assertEquals(u1, u1);
        assertNotEquals(u1, u2);
        assertNotEquals(u1, "not-a-user");

        Trainee tr1 = new Trainee(1L, LocalDate.of(2000, 1, 1), "Addr", u1);
        Trainee tr2 = new Trainee(2L, LocalDate.of(2000, 1, 1), "Addr", u1);
        assertEquals(tr1, tr1);
        assertNotEquals(tr1, tr2);
        assertNotEquals(tr1, "not-a-trainee");

        Trainer tn1 = new Trainer(1L, t1, u1);
        Trainer tn2 = new Trainer(2L, t2, u2);
        assertEquals(tn1, tn1);
        assertNotEquals(tn1, tn2);
        assertNotEquals(tn1, "not-a-trainer");

        Training tg1 = new Training(1L, 1L, 1L, "Session", t1, LocalDate.of(2026, 1, 1), 60);
        Training tg2 = new Training(1L, 1L, 1L, "Other", t1, LocalDate.of(2026, 1, 1), 60);
        assertEquals(tg1, tg1);
        assertNotEquals(tg1, tg2);
        assertNotEquals(tg1, "not-a-training");
    }
}