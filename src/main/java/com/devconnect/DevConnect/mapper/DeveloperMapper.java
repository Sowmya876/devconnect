package com.devconnect.DevConnect.mapper;

import com.devconnect.DevConnect.dto.common.DeveloperSummaryDTO;
import com.devconnect.DevConnect.dto.common.SkillSummaryDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Entity -> response DTO conversion for developers. Used only by the service layer.
 * (Request DTO -> entity is done in the service because it needs repositories to resolve skills.)
 */
@Component
public class DeveloperMapper {

    public DeveloperResponseDTO toResponse(Developer developer) {
        List<SkillSummaryDTO> skills = developer.getSkills() == null ? List.of()
                : developer.getSkills().stream()
                .sorted(Comparator.comparing(Skill::getName, String.CASE_INSENSITIVE_ORDER))
                .map(this::toSkillSummary)
                .toList();

        return new DeveloperResponseDTO(
                developer.getDeveloperId(),
                developer.getName(),
                developer.getEmail(),
                developer.getPhoneNumber(),
                developer.getBio(),
                developer.getCity(),
                developer.getYearsOfExperience(),
                developer.getGithubInURL(),
                developer.getLinkedInURL(),
                skills,
                developer.getCreatedAt(),
                developer.getUpdatedAt()
        );
    }

    public List<DeveloperResponseDTO> toResponseList(List<Developer> developers) {
        return developers.stream().map(this::toResponse).toList();
    }

    public SkillSummaryDTO toSkillSummary(Skill skill) {
        return new SkillSummaryDTO(skill.getSkillId(), skill.getName(), skill.getCategory());
    }

    public DeveloperSummaryDTO toSummary(Developer developer) {
        return new DeveloperSummaryDTO(developer.getDeveloperId(), developer.getName(), developer.getEmail());
    }
}
