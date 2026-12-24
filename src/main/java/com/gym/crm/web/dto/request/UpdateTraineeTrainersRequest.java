package com.gym.crm.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UpdateTraineeTrainersRequest(
        @NotNull(message = "Trainers list is required")
        List<@NotBlank(message = "Trainer username must not be blank") String> trainerUsernames
) {
}