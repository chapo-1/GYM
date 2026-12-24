package com.gym.crm.service;

import com.gym.crm.model.Training;
import com.gym.crm.model.TrainingType;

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

    Training addTraining(
            String authenticatedUsername,
            String authenticatedPassword,
            String traineeUsername,
            String trainerUsername,
            String trainingName,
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

    List<TrainingType> getAllTrainingTypes(String authenticatedUsername, String authenticatedPassword);
}