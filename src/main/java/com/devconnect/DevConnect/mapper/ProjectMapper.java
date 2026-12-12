package com.devconnect.DevConnect.mapper;

import com.devconnect.DevConnect.dto.project.ProjectMemberResponseDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/** Entity -> response DTO conversion for projects. Used only by the service layer. */
@Component
public class ProjectMapper {

    private final DeveloperMapper developerMapper;

    public ProjectMapper(DeveloperMapper developerMapper) {
        this.developerMapper = developerMapper;
    }

    public ProjectResponseDTO toResponse(Project project) {
        List<ProjectMemberResponseDTO> members = project.getMembers().stream()
                .sorted(Comparator.comparing(m -> m.getDeveloper().getDeveloperId()))
                .map(this::toMemberResponse)
                .toList();

        return new ProjectResponseDTO(
                project.getProjectId(),
                project.getTitle(),
                project.getDescription(),
                project.getStatus(),
                developerMapper.toSummary(project.getOwner()),
                members,
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }

    public List<ProjectResponseDTO> toResponseList(List<Project> projects) {
        return projects.stream().map(this::toResponse).toList();
    }

    private ProjectMemberResponseDTO toMemberResponse(ProjectMember member) {
        return new ProjectMemberResponseDTO(
                member.getDeveloper().getDeveloperId(),
                member.getDeveloper().getName(),
                member.getMemberRole(),
                member.getJoinedAt()
        );
    }
}
