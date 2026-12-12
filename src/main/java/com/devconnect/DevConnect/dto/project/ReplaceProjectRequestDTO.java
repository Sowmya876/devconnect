package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;

import java.util.List;

/**
 * Request body for PUT /api/v1/projects/{id} (full update).
 *  - title, description, status, ownerId are all required (400 if missing).
 *  - members REPLACES the member list; omitted/null => project ends up with no members.
 * projectId, createdAt and updatedAt stay server-controlled.
 */
public record ReplaceProjectRequestDTO(
        String title,
        String description,
        ProjectStatus status,
        Long ownerId,
        List<ProjectMemberRequestDTO> members
) {
}
