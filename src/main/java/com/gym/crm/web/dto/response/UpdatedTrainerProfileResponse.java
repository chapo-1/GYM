package com.gym.crm.web.dto.response;

import java.util.List;

public record UpdatedTrainerProfileResponse(
        String username,
        String firstName,
        String lastName,
        String specialization,
        Boolean isActive,
        List<TraineeSummaryDto> trainees
) {
}