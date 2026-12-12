package com.devconnect.DevConnect.dto.developer;

import java.util.List;

/**
 * Request body for PUT /api/v1/developers/{id} (full update).
 *
 * PUT replaces the whole editable state of the developer:
 *  - name, email, phoneNumber, bio are required (400 if missing/blank).
 *  - city, yearsOfExperience, gitHubUrl, linkedInUrl: omitted or null => stored as null.
 *  - skills: omitted or null => developer ends up with no skills.
 * The id comes from the path; developerId, createdAt and updatedAt are never accepted.
 */
public record ReplaceDeveloperRequestDTO(
        String name,
        String email,
        String phoneNumber,
        String bio,
        String city,
        Double yearsOfExperience,
        String gitHubUrl,
        String linkedInUrl,
        List<String> skills
) {
}
