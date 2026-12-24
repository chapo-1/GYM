package com.gym.crm.web.dto.response;

import java.util.List;

public record TrainerProfileResponse(
        String firstName,
        String lastName,
        String specialization,
        Boolean isActive,
        List<TraineeSummaryDto> trainees
) {
}