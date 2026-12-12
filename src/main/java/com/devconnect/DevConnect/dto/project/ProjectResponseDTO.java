package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.dto.common.DeveloperSummaryDTO;
import com.devconnect.DevConnect.model.ProjectStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response body for every project endpoint (single object and lists).
 * The owner and members are bounded summaries, never full Developer entities.
 */
public record ProjectResponseDTO(
        Long id,
        String title,
        String description,
        ProjectStatus status,
        DeveloperSummaryDTO owner,
        List<ProjectMemberResponseDTO> members,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
