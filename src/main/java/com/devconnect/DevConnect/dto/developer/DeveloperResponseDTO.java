package com.devconnect.DevConnect.dto.developer;

import com.devconnect.DevConnect.dto.common.SkillSummaryDTO;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response body for every developer endpoint (single object and lists).
 * Skills are bounded summaries; projects are NOT nested here (use
 * GET /api/v1/projects/developer/{id}) so there is no recursive entity graph.
 */
public record DeveloperResponseDTO(
        Long id,
        String name,
        String email,
        String phoneNumber,
        String bio,
        String city,
        Double yearsOfExperience,
        String gitHubUrl,
        String linkedInUrl,
        List<SkillSummaryDTO> skills,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
