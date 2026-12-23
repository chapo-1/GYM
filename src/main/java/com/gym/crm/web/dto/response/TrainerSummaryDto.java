package com.gym.crm.web.dto.response;

public record TrainerSummaryDto(
        String username,
        String firstName,
        String lastName,
        String specialization
) {
}