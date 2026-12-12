package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;

import java.util.List;

/**
 * Request body for POST /api/v1/projects.
 *  - title, description, ownerId are required.
 *  - status is optional (defaults to OPEN).
 *  - members is optional; each developerId is resolved through the repository (404 if unknown)
 *    and the same developer may appear only once (409 otherwise).
 */
public record CreateProjectRequestDTO(
        String title,
        String description,
        ProjectStatus status,
        Long ownerId,
        List<ProjectMemberRequestDTO> members
) {
}
