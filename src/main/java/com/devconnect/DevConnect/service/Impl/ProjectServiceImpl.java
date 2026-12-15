package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.MemberRole;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectStatus;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;

    public ProjectServiceImpl(ProjectRepository projectRepository, DeveloperRepository developerRepository) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProjectResponseDTO getProjectById(Long projectId) {
        Project project = findProjectOrThrow(projectId);
        return ProjectResponseDTO.from(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return projectRepository.findProjectsBySkill(skill.trim())
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer not found with id: " + developerId);
        }
        return projectRepository.findProjectsByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO requestDTO) {
        Developer owner = findDeveloperOrThrow(requestDTO.getOwnerId());
        String title = requestDTO.getTitle().trim();

        if (projectRepository.existsByOwnerDeveloperIdAndTitleIgnoreCase(owner.getDeveloperId(), title)) {
            throw new ConflictException("Developer " + owner.getDeveloperId() + " already owns a project titled '" + title + "'");
        }

        Project project = new Project();
        project.setTitle(title);
        project.setDescription(requestDTO.getDescription().trim());
        project.setStatus(requestDTO.getStatus() != null ? requestDTO.getStatus() : ProjectStatus.OPEN);
        project.setOwner(owner);
        project.getMembers().addAll(buildMembers(project, requestDTO.getMembers()));

        Project savedProject = projectRepository.save(project);
        return ProjectResponseDTO.from(savedProject);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long projectId, UpdateProjectRequestDTO requestDTO) {
        Project existing = findProjectOrThrow(projectId);
        Developer owner = findDeveloperOrThrow(requestDTO.getOwnerId());
        String title = requestDTO.getTitle().trim();

        if (projectRepository.existsByOwnerDeveloperIdAndTitleIgnoreCaseAndProjectIdNot(
                owner.getDeveloperId(), title, projectId)) {
            throw new ConflictException("Developer " + owner.getDeveloperId() + " already owns another project titled '" + title + "'");
        }

        List<ProjectMember> newMembers = buildMembers(existing, requestDTO.getMembers());
        replaceMembers(existing, newMembers);

        existing.setTitle(title);
        existing.setDescription(requestDTO.getDescription().trim());
        existing.setStatus(requestDTO.getStatus());
        existing.setOwner(owner);
        existing.setUpdatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS));

        Project savedProject = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(savedProject);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long projectId, PatchProjectRequestDTO requestDTO) {
        Project existing = findProjectOrThrow(projectId);

        Developer targetOwner = requestDTO.getOwnerId() != null
                ? findDeveloperOrThrow(requestDTO.getOwnerId())
                : existing.getOwner();
        String targetTitle = requestDTO.getTitle() != null
                ? requestDTO.getTitle().trim()
                : existing.getTitle();

        if ((requestDTO.getOwnerId() != null || requestDTO.getTitle() != null)
                && projectRepository.existsByOwnerDeveloperIdAndTitleIgnoreCaseAndProjectIdNot(
                        targetOwner.getDeveloperId(), targetTitle, projectId)) {
            throw new ConflictException("Developer " + targetOwner.getDeveloperId() + " already owns another project titled '" + targetTitle + "'");
        }

        if (requestDTO.getTitle() != null) {
            existing.setTitle(targetTitle);
        }
        if (requestDTO.getDescription() != null) {
            existing.setDescription(requestDTO.getDescription().trim());
        }
        if (requestDTO.getStatus() != null) {
            existing.setStatus(requestDTO.getStatus());
        }
        if (requestDTO.getOwnerId() != null) {
            existing.setOwner(targetOwner);
        }
        if (requestDTO.getMembers() != null) {
            List<ProjectMember> newMembers = buildMembers(existing, requestDTO.getMembers());
            replaceMembers(existing, newMembers);
        }

        existing.setUpdatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS));
        Project savedProject = projectRepository.saveAndFlush(existing);
        return ProjectResponseDTO.from(savedProject);
    }

    private Project findProjectOrThrow(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
    }

    private List<ProjectMember> buildMembers(Project project, List<ProjectMemberRequestDTO> memberRequests) {
        if (memberRequests == null || memberRequests.isEmpty()) {
            return List.of();
        }
        Set<Long> seenDeveloperIds = new HashSet<>();
        List<ProjectMember> members = new ArrayList<>();
        for (ProjectMemberRequestDTO memberRequest : memberRequests) {
            Long devId = memberRequest.getDeveloperId();
            if (!seenDeveloperIds.add(devId)) {
                throw new ConflictException("Duplicate member developerId in project members: " + devId);
            }
            Developer memberDev = findDeveloperOrThrow(devId);
            ProjectMember member = new ProjectMember();
            member.setProject(project);
            member.setDeveloper(memberDev);
            member.setMemberRole(memberRequest.getMemberRole() != null ? memberRequest.getMemberRole() : MemberRole.CONTRIBUTOR);
            members.add(member);
        }
        return members;
    }

    private void replaceMembers(Project existing, List<ProjectMember> newMembers) {
        // Flush deletions before inserting replacements to satisfy uc_project_memner unique constraint.
        existing.getMembers().clear();
        projectRepository.saveAndFlush(existing);
        existing.getMembers().addAll(newMembers);
    }
}
