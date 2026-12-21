package com.gym.crm.storage;

import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;
import com.gym.crm.model.Training;

import java.util.List;

public record InitialStorageData(
        List<Trainee> trainees,
        List<Trainer> trainers,
        List<Training> trainings
) {
    public InitialStorageData {
        trainees = trainees == null ? List.of() : List.copyOf(trainees);
        trainers = trainers == null ? List.of() : List.copyOf(trainers);
        trainings = trainings == null ? List.of() : List.copyOf(trainings);
    }
}