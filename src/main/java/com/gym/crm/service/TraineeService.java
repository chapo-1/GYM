package com.gym.crm.service;

import com.gym.crm.model.Trainee;
import com.gym.crm.model.Trainer;

import java.util.Collection;
import java.util.List;

public interface TraineeService {
    Trainee create(Trainee trainee);

    boolean authenticate(String username, String password);

    Trainee findByUsername(String username, String password);

    void changePassword(String username, String oldPassword, String newPassword);

    Trainee update(String username, String password, Trainee updatedTrainee);

    Trainee activate(String username, String password);

    Trainee deactivate(String username, String password);

    void deleteByUsername(String username, String password);

    List<Trainer> getUnassignedActiveTrainers(String username, String password);

    Trainee updateTrainersList(String username, String password, Collection<String> trainerUsernames);
}