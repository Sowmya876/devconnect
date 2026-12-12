package com.devconnect.DevConnect.dto.developer;

import java.util.List;

/**
 * Request body for PATCH /api/v1/developers/{id} (partial update).
 *
 * Rules:
 *  - A field that is omitted OR sent as explicit null is left unchanged.
 *  - Required fields (name, email, phoneNumber, bio) cannot be blanked: "" => 400.
 *  - Optional text fields (city, gitHubUrl, linkedInUrl) are cleared by sending "" (empty string).
 *  - skills: if present, REPLACES the developer's skill list; [] removes all skills.
 */
public record PatchDeveloperRequestDTO(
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
