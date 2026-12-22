package com.gym.crm.model;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DomainModelTest {

    @Test
    void userToStringMasksPassword() {
        User user = new User("John", "Smith", "John.Smith", "SuperSecret1", Boolean.TRUE);

        String text = user.toString();

        assertTrue(text.contains("John.Smith"));
        assertTrue(text.contains("[PROTECTED]"));
        assertFalse(text.contains("SuperSecret1"));
    }

    @Test
    void traineeTrainerHelpersMaintainBothSidesOfAssociation() {
        Trainee trainee = new Trainee(
                LocalDate.of(1998, 5, 10),
                "10 Main St",
                new User("Jane", "Doe", "Jane.Doe", "Pass123456", Boolean.TRUE)
        );
        Trainer trainer1 = new Trainer(
                new TrainingType(1L, "fitness"),
                new User("Alex", "Taylor", "Alex.Taylor", "Pass123456", Boolean.TRUE)
        );
        Trainer trainer2 = new Trainer(
                new TrainingType(2L, "yoga"),
                new User("Maya", "Brooks", "Maya.Brooks", "Pass123456", Boolean.TRUE)
        );
        setId(trainee, 1L);
        setId(trainer1, 10L);
        setId(trainer2, 20L);

        trainee.addTrainer(trainer1);
        trainee.addTrainer(trainer2);
        assertEquals(2, trainee.getTrainers().size());
        assertTrue(trainer1.getTrainees().contains(trainee));
        assertTrue(trainer2.getTrainees().contains(trainee));

        trainee.removeTrainer(trainer1);
        assertEquals(1, trainee.getTrainers().size());
        assertFalse(trainer1.getTrainees().contains(trainee));
        assertTrue(trainer2.getTrainees().contains(trainee));

        trainee.clearTrainers();
        assertTrue(trainee.getTrainers().isEmpty());
        assertFalse(trainer2.getTrainees().contains(trainee));
    }

    @Test
    void jpaSafeEqualsAndHashCodeFollowEntityIdSemantics() {
        TrainingType t1 = new TrainingType(1L, "yoga");
        TrainingType t1SameId = new TrainingType(1L, "yoga");
        TrainingType t2 = new TrainingType(2L, "fitness");
        TrainingType tNull1 = new TrainingType(null, "yoga");
        TrainingType tNull2 = new TrainingType(null, "yoga");
        assertEntityEqualsContract(t1, t1SameId, t2, tNull1, tNull2);

        User u1 = withId(new User("A", "B", "A.B", "Pass123456", Boolean.TRUE), 1L);
        User u1Same = withId(new User("X", "Y", "X.Y", "OtherPass1", Boolean.FALSE), 1L);
        User u2 = withId(new User("A", "B", "A.B", "Pass123456", Boolean.TRUE), 2L);
        User uNull1 = new User("A", "B", "A.B", "Pass123456", Boolean.TRUE);
        User uNull2 = new User("A", "B", "A.B", "Pass123456", Boolean.TRUE);
        assertEntityEqualsContract(u1, u1Same, u2, uNull1, uNull2);

        Trainee tr1 = withId(new Trainee(LocalDate.of(2000, 1, 1), "Addr", u1), 1L);
        Trainee tr1Same = withId(new Trainee(LocalDate.of(2001, 2, 2), "Other", u2), 1L);
        Trainee tr2 = withId(new Trainee(LocalDate.of(2000, 1, 1), "Addr", u1), 2L);
        Trainee trNull1 = new Trainee(LocalDate.of(2000, 1, 1), "Addr", u1);
        Trainee trNull2 = new Trainee(LocalDate.of(2000, 1, 1), "Addr", u1);
        assertEntityEqualsContract(tr1, tr1Same, tr2, trNull1, trNull2);

        Trainer tn1 = withId(new Trainer(t1, u1), 1L);
        Trainer tn1Same = withId(new Trainer(t2, u2), 1L);
        Trainer tn2 = withId(new Trainer(t1, u1), 2L);
        Trainer tnNull1 = new Trainer(t1, u1);
        Trainer tnNull2 = new Trainer(t1, u1);
        assertEntityEqualsContract(tn1, tn1Same, tn2, tnNull1, tnNull2);

        Training tg1 = withId(new Training(tr1, tn1, "Session", t1, LocalDate.of(2026, 1, 1), 60), 1L);
        Training tg1Same = withId(new Training(tr2, tn2, "Other", t2, LocalDate.of(2026, 2, 2), 30), 1L);
        Training tg2 = withId(new Training(tr1, tn1, "Session", t1, LocalDate.of(2026, 1, 1), 60), 2L);
        Training tgNull1 = new Training(tr1, tn1, "Session", t1, LocalDate.of(2026, 1, 1), 60);
        Training tgNull2 = new Training(tr1, tn1, "Session", t1, LocalDate.of(2026, 1, 1), 60);
        assertEntityEqualsContract(tg1, tg1Same, tg2, tgNull1, tgNull2);
    }

    @Test
    void entityToStringDoesNotExposePasswordsOrRecurse() {
        User u = new User("John", "Smith", "John.Smith", "Secret9999", Boolean.TRUE);
        TrainingType type = new TrainingType(1L, "cardio");
        Trainee trainee = new Trainee(LocalDate.of(1999, 1, 1), "Main St", u);
        Trainer trainer = new Trainer(type, u);
        Training training = new Training(trainee, trainer, "Morning Run", type, LocalDate.of(2026, 3, 1), 40);

        assertFalse(type.toString().isBlank());
        assertFalse(trainee.toString().contains("Secret9999"));
        assertFalse(trainer.toString().contains("Secret9999"));
        assertFalse(training.toString().contains("Secret9999"));
    }

    private static <T> void assertEntityEqualsContract(T e1, T e1SameId, T e2, T eNull1, T eNull2) {
        assertEquals(e1, e1);
        assertEquals(e1, e1SameId);
        assertEquals(e1.hashCode(), e1SameId.hashCode());
        assertEquals(e1.hashCode(), eNull1.hashCode());
        assertNotEquals(e1, e2);
        assertNotEquals(e1, eNull1);
        assertNotEquals(eNull1, eNull2);
        assertNotEquals(e1, null);
        assertNotEquals(e1, "not-an-entity");
    }

    private static <T> T withId(T entity, Long id) {
        setId(entity, id);
        return entity;
    }

    private static void setId(Object entity, Long id) {
        try {
            Field field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(entity, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to set id on " + entity.getClass().getSimpleName(), e);
        }
    }
}