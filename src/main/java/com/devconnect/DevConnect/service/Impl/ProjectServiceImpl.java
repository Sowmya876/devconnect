package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.ReplaceProjectRequestDTO;
import com.devconnect.DevConnect.exception.BadRequestException;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.mapper.ProjectMapper;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectMemberRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectMapper projectMapper;

    public ProjectServiceImpl(ProjectRepository projectRepository,
                              DeveloperRepository developerRepository,
                              ProjectMemberRepository projectMemberRepository,
                              ProjectMapper projectMapper) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.projectMapper = projectMapper;
    }

    // ─── Reads ────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectMapper.toResponseList(projectRepository.findAllByOrderByProjectIdAsc());
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        return projectMapper.toResponse(findProjectOrThrow(projectId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new BadRequestException("Query parameter 'skill' must not be blank");
        }
        return projectMapper.toResponseList(projectRepository.findProjectsBySkill(skill.trim()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer with id " + developerId + " not found");
        }
        return projectMapper.toResponseList(projectRepository.findProjectsByDeveloperId(developerId));
    }

    // ─── Create (POST) ────────────────────────────────────────────

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO request) {
        String title = requireText(request.title(), "title");
        String description = requireText(request.description(), "description");
        Developer owner = findOwner(request.ownerId());

        if (projectRepository.existsByOwnerDeveloperIdAndTitleIgnoreCase(owner.getDeveloperId(), title)) {
            throw new ConflictException("Developer " + owner.getDeveloperId()
                    + " already owns a project titled '" + title + "'");
        }

        Project project = new Project();
        project.setTitle(title);
        project.setDescription(description);
        project.setStatus(request.status() != null ? request.status() : ProjectStatus.OPEN);
        project.setOwner(owner);
        syncMembers(project, request.members());
        // projectId, createdAt, updatedAt are server-managed (@GeneratedValue / @PrePersist)

        return projectMapper.toResponse(projectRepository.save(project));
    }

    // ─── Full update (PUT) ────────────────────────────────────────

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, ReplaceProjectRequestDTO request) {
        Project project = findProjectOrThrow(projectId);

        String title = requireText(request.title(), "title");
        String description = requireText(request.description(), "description");
        if (request.status() == null) throw new BadRequestException("'status' is required for a full update");
        Developer owner = findOwner(request.ownerId());

        checkTitleConflict(owner.getDeveloperId(), title, projectId);

        project.setTitle(title);
        project.setDescription(description);
        project.setStatus(request.status());
        project.setOwner(owner);
        syncMembers(project, request.members()); // null => no members

        return projectMapper.toResponse(projectRepository.saveAndFlush(project));
    }

    // ─── Partial update (PATCH) ───────────────────────────────────

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO request) {
        Project project = findProjectOrThrow(projectId);

        String newTitle = request.title() != null ? requireText(request.title(), "title") : project.getTitle();
        Developer newOwner = request.ownerId() != null ? findOwner(request.ownerId()) : project.getOwner();

        boolean titleChanged = !newTitle.equalsIgnoreCase(project.getTitle());
        boolean ownerChanged = !Objects.equals(newOwner.getDeveloperId(), project.getOwner().getDeveloperId());
        if (titleChanged || ownerChanged) {
            checkTitleConflict(newOwner.getDeveloperId(), newTitle, projectId);
        }

        project.setTitle(newTitle);
        project.setOwner(newOwner);
        if (request.description() != null) project.setDescription(requireText(request.description(), "description"));
        if (request.status() != null) project.setStatus(request.status());
        if (request.members() != null) syncMembers(project, request.members());

        return projectMapper.toResponse(projectRepository.saveAndFlush(project));
    }

    // ─── Helpers ──────────────────────────────────────────────────

    private Project findProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project with id " + projectId + " not found"));
    }

    private Developer findOwner(Long ownerId) {
        if (ownerId == null) throw new BadRequestException("'ownerId' is required");
        return developerRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("Owner developer with id " + ownerId + " not found"));
    }

    private void checkTitleConflict(Long ownerId, String title, Long projectId) {
        if (projectRepository.existsByOwnerDeveloperIdAndTitleIgnoreCaseAndProjectIdNot(ownerId, title, projectId)) {
            throw new ConflictException("Developer " + ownerId + " already owns a project titled '" + title + "'");
        }
    }

    /**
     * Makes the project's member list match the request:
     *  - every developerId is resolved through DeveloperRepository (404 if unknown);
     *  - a developer listed twice => 409 (matches the unique (project_id, developer_id) constraint);
     *  - existing members that stay keep their row and joinedAt, only the role is updated;
     *  - members no longer listed are deleted; new ones are added (role defaults to CONTRIBUTOR).
     */
    private void syncMembers(Project project, List<ProjectMemberRequestDTO> requested) {
        Map<Long, MemberRole> wanted = new LinkedHashMap<>();
        Map<Long, Developer> developers = new LinkedHashMap<>();

        if (requested != null) {
            for (ProjectMemberRequestDTO item : requested) {
                if (item == null || item.developerId() == null) {
                    throw new BadRequestException("Each member needs a 'developerId'");
                }
                Long devId = item.developerId();
                if (wanted.containsKey(devId)) {
                    throw new ConflictException("Developer " + devId + " is listed more than once in members");
                }
                Developer developer = developerRepository.findById(devId)
                        .orElseThrow(() -> new ResourceNotFoundException("Member developer with id " + devId + " not found"));
                wanted.put(devId, item.role() != null ? item.role() : MemberRole.CONTRIBUTOR);
                developers.put(devId, developer);
            }
        }

        // Update or remove existing members.
        Iterator<ProjectMember> it = project.getMembers().iterator();
        while (it.hasNext()) {
            ProjectMember member = it.next();
            Long devId = member.getDeveloper().getDeveloperId();
            if (wanted.containsKey(devId)) {
                member.setMemberRole(wanted.remove(devId));
            } else {
                it.remove();
                member.getDeveloper().getEnrolledProjects().remove(member);
                if (member.getId() != null) projectMemberRepository.delete(member);
            }
        }

        // Add the new ones (persisted through Project.members cascade = ALL).
        List<ProjectMember> toAdd = new ArrayList<>();
        for (Map.Entry<Long, MemberRole> entry : wanted.entrySet()) {
            ProjectMember member = new ProjectMember();
            member.setProject(project);
            member.setDeveloper(developers.get(entry.getKey()));
            member.setMemberRole(entry.getValue());
            toAdd.add(member);
        }
        project.getMembers().addAll(toAdd);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("'" + field + "' is required and must not be blank");
        }
        return value.trim();
    }
}
