package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.ReplaceDeveloperRequestDTO;

import java.util.List;

public interface DeveloperService {

    /** All developers, ordered by id. Empty list when there are none. */
    List<DeveloperResponseDTO> getAllDevelopers();

    /** @throws com.devconnect.DevConnect.exception.ResourceNotFoundException if the id does not exist */
    DeveloperResponseDTO getDeveloperById(Long developerId);

    /** Developers having the given skill name (case-insensitive). Empty list when none match. */
    List<DeveloperResponseDTO> getDevelopersBySkill(String skill);

    /** @throws com.devconnect.DevConnect.exception.ConflictException on duplicate email/phone/LinkedIn/GitHub */
    DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO);

    /** Full update (PUT). */
    DeveloperResponseDTO replaceDeveloper(Long developerId, ReplaceDeveloperRequestDTO requestDTO);

    /** Partial update (PATCH): null/omitted fields stay unchanged. */
    DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO);
}
