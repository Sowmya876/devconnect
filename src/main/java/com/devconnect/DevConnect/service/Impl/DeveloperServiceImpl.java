package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.ReplaceDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.mapper.DeveloperMapper;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    /** Category given to a skill that is created on the fly from a developer request. */
    private static final String DEFAULT_SKILL_CATEGORY = "General";

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;
    private final DeveloperMapper developerMapper;

    public DeveloperServiceImpl(DeveloperRepository developerRepository,
                                SkillRepository skillRepository,
                                DeveloperMapper developerMapper) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
        this.developerMapper = developerMapper;
    }

    // ─── Reads ────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerMapper.toResponseList(developerRepository.findAll(Sort.by("developerId")));
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperById(Long developerId) {
        return developerMapper.toResponse(findDeveloperOrThrow(developerId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (isBlank(skill)) {
            throw new BadRequestException("Query parameter 'skill' must not be blank");
        }
        return developerMapper.toResponseList(developerRepository.findDevelopersBySkill(skill.trim()));
    }

    // ─── Create (POST) ────────────────────────────────────────────

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO request) {
        String name = requireText(request.getName(), "name");
        String email = requireText(request.getEmail(), "email");
        String phone = requireText(request.getPhoneNumber(), "phoneNumber");
        String bio = requireText(request.getBio(), "bio");
        String gitHub = blankToNull(request.getGitHubUrl());
        String linkedIn = blankToNull(request.getLinkedInUrl());
        validateExperience(request.getYearsOfExperience());

        // Duplicate rules: email, phone, LinkedIn and GitHub are unique columns.
        checkDuplicates(email, phone, linkedIn, gitHub, null);

        Developer developer = new Developer();
        developer.setName(name);
        developer.setEmail(email);
        developer.setPhoneNumber(phone);
        developer.setBio(bio);
        developer.setCity(blankToNull(request.getCity()));
        developer.setYearsOfExperience(request.getYearsOfExperience());
        developer.setGithubInURL(gitHub);
        developer.setLinkedInURL(linkedIn);
        replaceSkills(developer, request.getSkills());
        // developerId, createdAt, updatedAt are set by the database / @PrePersist

        Developer saved = developerRepository.save(developer);
        return developerMapper.toResponse(saved);
    }

    // ─── Full update (PUT) ────────────────────────────────────────

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, ReplaceDeveloperRequestDTO request) {
        Developer developer = findDeveloperOrThrow(developerId);

        String name = requireText(request.name(), "name");
        String email = requireText(request.email(), "email");
        String phone = requireText(request.phoneNumber(), "phoneNumber");
        String bio = requireText(request.bio(), "bio");
        String gitHub = blankToNull(request.gitHubUrl());
        String linkedIn = blankToNull(request.linkedInUrl());
        validateExperience(request.yearsOfExperience());

        checkDuplicates(email, phone, linkedIn, gitHub, developerId);

        // Every editable field is overwritten; optional fields not sent become null.
        developer.setName(name);
        developer.setEmail(email);
        developer.setPhoneNumber(phone);
        developer.setBio(bio);
        developer.setCity(blankToNull(request.city()));
        developer.setYearsOfExperience(request.yearsOfExperience());
        developer.setGithubInURL(gitHub);
        developer.setLinkedInURL(linkedIn);
        replaceSkills(developer, request.skills());
        // developerId and createdAt are preserved; @PreUpdate refreshes updatedAt.

        return developerMapper.toResponse(developerRepository.saveAndFlush(developer));
    }

    // ─── Partial update (PATCH) ───────────────────────────────────

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO request) {
        Developer developer = findDeveloperOrThrow(developerId);

        // Required fields: null = unchanged, blank = 400.
        if (request.name() != null) developer.setName(requireText(request.name(), "name"));
        if (request.bio() != null) developer.setBio(requireText(request.bio(), "bio"));

        if (request.email() != null) {
            String email = requireText(request.email(), "email");
            if (developerRepository.existsByEmailIgnoreCaseAndDeveloperIdNot(email, developerId)) {
                throw new ConflictException("Email '" + email + "' is already used by another developer");
            }
            developer.setEmail(email);
        }
        if (request.phoneNumber() != null) {
            String phone = requireText(request.phoneNumber(), "phoneNumber");
            if (developerRepository.existsByPhoneNumberAndDeveloperIdNot(phone, developerId)) {
                throw new ConflictException("Phone number '" + phone + "' is already used by another developer");
            }
            developer.setPhoneNumber(phone);
        }

        // Optional fields: null = unchanged, "" = clear.
        if (request.city() != null) developer.setCity(blankToNull(request.city()));
        if (request.gitHubUrl() != null) {
            String gitHub = blankToNull(request.gitHubUrl());
            if (gitHub != null && developerRepository.existsByGithubInURLAndDeveloperIdNot(gitHub, developerId)) {
                throw new ConflictException("GitHub URL is already used by another developer");
            }
            developer.setGithubInURL(gitHub);
        }
        if (request.linkedInUrl() != null) {
            String linkedIn = blankToNull(request.linkedInUrl());
            if (linkedIn != null && developerRepository.existsByLinkedInURLAndDeveloperIdNot(linkedIn, developerId)) {
                throw new ConflictException("LinkedIn URL is already used by another developer");
            }
            developer.setLinkedInURL(linkedIn);
        }
        if (request.yearsOfExperience() != null) {
            validateExperience(request.yearsOfExperience());
            developer.setYearsOfExperience(request.yearsOfExperience());
        }
        if (request.skills() != null) replaceSkills(developer, request.skills());

        return developerMapper.toResponse(developerRepository.saveAndFlush(developer));
    }

    // ─── Helpers ──────────────────────────────────────────────────

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer with id " + developerId + " not found"));
    }

    /** Checks the unique columns. excludeId = null on create, the developer's own id on update. */
    private void checkDuplicates(String email, String phone, String linkedIn, String gitHub, Long excludeId) {
        boolean emailTaken = excludeId == null
                ? developerRepository.existsByEmailIgnoreCase(email)
                : developerRepository.existsByEmailIgnoreCaseAndDeveloperIdNot(email, excludeId);
        if (emailTaken) throw new ConflictException("Email '" + email + "' is already used by another developer");

        boolean phoneTaken = excludeId == null
                ? developerRepository.existsByPhoneNumber(phone)
                : developerRepository.existsByPhoneNumberAndDeveloperIdNot(phone, excludeId);
        if (phoneTaken) throw new ConflictException("Phone number '" + phone + "' is already used by another developer");

        if (linkedIn != null) {
            boolean taken = excludeId == null
                    ? developerRepository.existsByLinkedInURL(linkedIn)
                    : developerRepository.existsByLinkedInURLAndDeveloperIdNot(linkedIn, excludeId);
            if (taken) throw new ConflictException("LinkedIn URL is already used by another developer");
        }
        if (gitHub != null) {
            boolean taken = excludeId == null
                    ? developerRepository.existsByGithubInURL(gitHub)
                    : developerRepository.existsByGithubInURLAndDeveloperIdNot(gitHub, excludeId);
            if (taken) throw new ConflictException("GitHub URL is already used by another developer");
        }
    }

    /**
     * Resolves skill names through SkillRepository (case-insensitive) and creates any that
     * do not exist yet, then replaces the developer's skill list. null/[] => no skills.
     */
    private void replaceSkills(Developer developer, List<String> skillNames) {
        Map<String, String> uniqueNames = new LinkedHashMap<>(); // lower-case key -> original name
        if (skillNames != null) {
            for (String raw : skillNames) {
                if (!isBlank(raw)) uniqueNames.putIfAbsent(raw.trim().toLowerCase(), raw.trim());
            }
        }

        List<Skill> resolved = new ArrayList<>();
        for (String name : uniqueNames.values()) {
            Skill skill = skillRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> skillRepository.save(new Skill(name, DEFAULT_SKILL_CATEGORY)));
            resolved.add(skill);
        }

        if (developer.getSkills() != null) {
            developer.getSkills().clear();
        }
        developer.setSkills(resolved); // the model's setter appends to the (now empty) list
    }

    private void validateExperience(Double years) {
        if (years != null && (years < 0 || years > 60)) {
            throw new BadRequestException("yearsOfExperience must be between 0 and 60");
        }
    }

    private static String requireText(String value, String field) {
        if (isBlank(value)) throw new BadRequestException("'" + field + "' is required and must not be blank");
        return value.trim();
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
