package com.gym.crm.storage;

import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Component
public class InMemoryStorage {

    private Map<Long, Trainee> traineeStorage;
    private Map<Long, Trainer> trainerStorage;
    private Map<Long, Training> trainingStorage;

    private final AtomicLong traineeIdGenerator = new AtomicLong(0);
    private final AtomicLong trainerIdGenerator = new AtomicLong(0);
    private final AtomicLong trainingIdGenerator = new AtomicLong(0);
    private final AtomicLong userIdGenerator = new AtomicLong(0);
    private final AtomicBoolean initialized = new AtomicBoolean(false);

    @Autowired
    public void setTraineeStorage(@Qualifier("traineeStorage") Map<Long, Trainee> traineeStorage) {
        this.traineeStorage = Objects.requireNonNull(traineeStorage, "traineeStorage must not be null");
    }

    @Autowired
    public void setTrainerStorage(@Qualifier("trainerStorage") Map<Long, Trainer> trainerStorage) {
        this.trainerStorage = Objects.requireNonNull(trainerStorage, "trainerStorage must not be null");
    }

    @Autowired
    public void setTrainingStorage(@Qualifier("trainingStorage") Map<Long, Training> trainingStorage) {
        this.trainingStorage = Objects.requireNonNull(trainingStorage, "trainingStorage must not be null");
    }

    public void initialize(InitialStorageData data) {
        Objects.requireNonNull(data, "InitialStorageData must not be null");
        if (!initialized.compareAndSet(false, true)) {
            log.warn("InMemoryStorage is already initialized; skipping duplicate initialization");
            return;
        }

        for (Trainee trainee : data.trainees()) {
            Trainee copy = new Trainee(trainee);
            traineeStorage.put(copy.getId(), copy);
            traineeIdGenerator.accumulateAndGet(copy.getId(), Math::max);
            if (copy.getUser() != null && copy.getUser().getId() != null) {
                userIdGenerator.accumulateAndGet(copy.getUser().getId(), Math::max);
            }
        }

        for (Trainer trainer : data.trainers()) {
            Trainer copy = new Trainer(trainer);
            trainerStorage.put(copy.getId(), copy);
            trainerIdGenerator.accumulateAndGet(copy.getId(), Math::max);
            if (copy.getUser() != null && copy.getUser().getId() != null) {
                userIdGenerator.accumulateAndGet(copy.getUser().getId(), Math::max);
            }
        }

        for (Training training : data.trainings()) {
            Training copy = new Training(training);
            trainingStorage.put(copy.getId(), copy);
            trainingIdGenerator.accumulateAndGet(copy.getId(), Math::max);
        }

        log.info("Initialized InMemoryStorage with {} trainees, {} trainers, {} trainings",
                traineeStorage.size(), trainerStorage.size(), trainingStorage.size());
    }

    // --- Trainee namespace ---

    public Trainee saveTrainee(Trainee trainee) {
        Objects.requireNonNull(trainee, "Trainee must not be null");
        Trainee copy = new Trainee(trainee);
        long id = traineeIdGenerator.incrementAndGet();
        copy.setId(id);
        if (copy.getUser() != null && copy.getUser().getId() == null) {
            copy.getUser().setId(userIdGenerator.incrementAndGet());
        }
        traineeStorage.put(id, copy);
        log.debug("Stored new trainee with id={}", id);
        return new Trainee(copy);
    }

    public Optional<Trainee> updateTrainee(Trainee trainee) {
        Objects.requireNonNull(trainee, "Trainee must not be null");
        if (trainee.getId() == null) {
            return Optional.empty();
        }
        Trainee copy = new Trainee(trainee);
        Trainee previous = traineeStorage.replace(copy.getId(), copy);
        if (previous == null) {
            log.debug("Trainee update skipped; id={} not found", copy.getId());
            return Optional.empty();
        }
        log.debug("Updated trainee with id={}", copy.getId());
        return Optional.of(new Trainee(copy));
    }

    public boolean deleteTraineeById(Long id) {
        if (id == null) {
            return false;
        }
        boolean removed = traineeStorage.remove(id) != null;
        log.debug("Delete trainee id={} result={}", id, removed);
        return removed;
    }

    public Optional<Trainee> findTraineeById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(traineeStorage.get(id)).map(Trainee::new);
    }

    public List<Trainee> findAllTrainees() {
        return traineeStorage.values().stream()
                .map(Trainee::new)
                .toList();
    }

    public Optional<Trainee> findTraineeByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return traineeStorage.values().stream()
                .filter(trainee -> trainee.getUser() != null
                        && username.equalsIgnoreCase(trainee.getUser().getUsername()))
                .findFirst()
                .map(Trainee::new);
    }

    // --- Trainer namespace ---

    public Trainer saveTrainer(Trainer trainer) {
        Objects.requireNonNull(trainer, "Trainer must not be null");
        Trainer copy = new Trainer(trainer);
        long id = trainerIdGenerator.incrementAndGet();
        copy.setId(id);
        if (copy.getUser() != null && copy.getUser().getId() == null) {
            copy.getUser().setId(userIdGenerator.incrementAndGet());
        }
        trainerStorage.put(id, copy);
        log.debug("Stored new trainer with id={}", id);
        return new Trainer(copy);
    }

    public Optional<Trainer> updateTrainer(Trainer trainer) {
        Objects.requireNonNull(trainer, "Trainer must not be null");
        if (trainer.getId() == null) {
            return Optional.empty();
        }
        Trainer copy = new Trainer(trainer);
        Trainer previous = trainerStorage.replace(copy.getId(), copy);
        if (previous == null) {
            log.debug("Trainer update skipped; id={} not found", copy.getId());
            return Optional.empty();
        }
        log.debug("Updated trainer with id={}", copy.getId());
        return Optional.of(new Trainer(copy));
    }

    public Optional<Trainer> findTrainerById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(trainerStorage.get(id)).map(Trainer::new);
    }

    public List<Trainer> findAllTrainers() {
        return trainerStorage.values().stream()
                .map(Trainer::new)
                .toList();
    }

    public Optional<Trainer> findTrainerByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        return trainerStorage.values().stream()
                .filter(trainer -> trainer.getUser() != null
                        && username.equalsIgnoreCase(trainer.getUser().getUsername()))
                .findFirst()
                .map(Trainer::new);
    }

    // --- Training namespace ---

    public Training saveTraining(Training training) {
        Objects.requireNonNull(training, "Training must not be null");
        Training copy = new Training(training);
        long id = trainingIdGenerator.incrementAndGet();
        copy.setId(id);
        trainingStorage.put(id, copy);
        log.debug("Stored new training with id={}", id);
        return new Training(copy);
    }

    public Optional<Training> findTrainingById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(trainingStorage.get(id)).map(Training::new);
    }

    public List<Training> findAllTrainings() {
        return trainingStorage.values().stream()
                .map(Training::new)
                .toList();
    }
}