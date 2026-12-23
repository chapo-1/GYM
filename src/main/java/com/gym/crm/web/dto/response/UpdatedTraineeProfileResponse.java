package com.gym.crm.web.dto.response;

import java.time.LocalDate;
import java.util.List;

public record UpdatedTraineeProfileResponse(
        String username,
        String firstName,
        String lastName,
        LocalDate dateOfBirth,
        String address,
        Boolean isActive,
        List<TrainerSummaryDto> trainers
) {
}