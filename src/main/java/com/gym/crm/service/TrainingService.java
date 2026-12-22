package com.gym.crm.service;

import com.gym.crm.model.Training;

import java.time.LocalDate;
import java.util.List;

public interface TrainingService {
    Training addTraining(
            String authenticatedUsername,
            String authenticatedPassword,
            String traineeUsername,
            String trainerUsername,
            String trainingName,
            String trainingTypeName,
            LocalDate trainingDate,
            Integer trainingDuration
    );

    List<Training> getTraineeTrainings(
            String traineeUsername,
            String password,
            LocalDate fromDate,
            LocalDate toDate,
            String trainerName,
            String trainingTypeName
    );

    List<Training> getTrainerTrainings(
            String trainerUsername,
            String password,
            LocalDate fromDate,
            LocalDate toDate,
            String traineeName
    );
}