package com.gym.crm.service;

import com.gym.crm.model.Trainer;

public interface TrainerService {
    Trainer create(Trainer trainer);

    boolean authenticate(String username, String password);

    Trainer findByUsername(String username, String password);

    void changePassword(String username, String oldPassword, String newPassword);

    Trainer update(String username, String password, Trainer updatedTrainer);

    Trainer activate(String username, String password);

    Trainer deactivate(String username, String password);
}