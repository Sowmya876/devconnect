package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectStatus;

import java.util.List;

/**
 * Request body for PATCH /api/v1/projects/{id} (partial update).
 *  - A field that is omitted OR explicit null is left unchanged.
 *  - title/description cannot be blanked ("" => 400).
 *  - members: if present, REPLACES the member list; [] removes all members.
 */
public record PatchProjectRequestDTO(
        String title,
        String description,
        ProjectStatus status,
        Long ownerId,
        List<ProjectMemberRequestDTO> members
) {
}
