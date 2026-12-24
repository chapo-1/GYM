package com.gym.crm.web.controller;

import com.gym.crm.exception.AccessDeniedException;
import com.gym.crm.web.auth.AuthenticatedUser;

final class AuthorizationSupport {

    private AuthorizationSupport() {
    }

    static void requireSelf(AuthenticatedUser authenticatedUser, String targetUsername) {
        if (targetUsername == null || !authenticatedUser.username().equals(targetUsername.trim())) {
            throw new AccessDeniedException(
                    "Authenticated user is not allowed to access or modify another user's resource");
        }
    }

    static void requireParticipant(AuthenticatedUser authenticatedUser,
                                   String traineeUsername,
                                   String trainerUsername) {
        String caller = authenticatedUser.username();
        boolean isTrainee = traineeUsername != null && caller.equals(traineeUsername.trim());
        boolean isTrainer = trainerUsername != null && caller.equals(trainerUsername.trim());
        if (!isTrainee && !isTrainer) {
            throw new AccessDeniedException(
                    "Authenticated user must be either the trainee or trainer of the training");
        }
    }
}