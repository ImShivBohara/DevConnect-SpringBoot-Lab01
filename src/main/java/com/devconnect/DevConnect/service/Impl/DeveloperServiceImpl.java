package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.exception.ConflictException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.SkillRepository;
import com.devconnect.DevConnect.service.DeveloperService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class DeveloperServiceImpl implements DeveloperService {

    private static final String DEFAULT_SKILL_CATEGORY = "GENERAL";

    private final DeveloperRepository developerRepository;
    private final SkillRepository skillRepository;

    public DeveloperServiceImpl(DeveloperRepository developerRepository, SkillRepository skillRepository) {
        this.developerRepository = developerRepository;
        this.skillRepository = skillRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getAllDevelopers() {
        return developerRepository.findAll()
                .stream()
                .map(DeveloperResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public DeveloperResponseDTO getDeveloperByID(Long developerId) {
        Developer developer = findDeveloperOrThrow(developerId);
        return DeveloperResponseDTO.from(developer);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeveloperResponseDTO> getDevelopersBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            return List.of();
        }
        return developerRepository.findDevelopersBySkill(skill.trim())
                .stream()
                .map(DeveloperResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public DeveloperResponseDTO addDeveloper(CreateDeveloperRequestDTO requestDTO) {
        String email = requestDTO.getEmail().trim();
        String phoneNumber = requestDTO.getPhoneNumber().trim();
        String gitHubUrl = normalizeOptional(requestDTO.getGitHubUrl());
        String linkedInUrl = normalizeOptional(requestDTO.getLinkedInUrl());

        validateUniqueFields(null, email, phoneNumber, gitHubUrl, linkedInUrl);

        Developer newDeveloper = new Developer();
        newDeveloper.setName(requestDTO.getName().trim());
        newDeveloper.setEmail(email);
        newDeveloper.setPhoneNumber(phoneNumber);
        newDeveloper.setBio(requestDTO.getBio().trim());
        newDeveloper.setCity(normalizeOptional(requestDTO.getCity()));
        newDeveloper.setYearsOfExperience(requestDTO.getYearsOfExperience());
        newDeveloper.setGithubInURL(gitHubUrl);
        newDeveloper.setLinkedInURL(linkedInUrl);
        newDeveloper.setSkills(resolveSkills(requestDTO.getSkills()));

        Developer savedDeveloper = developerRepository.save(newDeveloper);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO replaceDeveloper(Long developerId, UpdateDeveloperRequestDTO requestDTO) {
        Developer existing = findDeveloperOrThrow(developerId);

        String email = requestDTO.getEmail().trim();
        String phoneNumber = requestDTO.getPhoneNumber().trim();
        String gitHubUrl = normalizeOptional(requestDTO.getGitHubUrl());
        String linkedInUrl = normalizeOptional(requestDTO.getLinkedInUrl());

        validateUniqueFields(developerId, email, phoneNumber, gitHubUrl, linkedInUrl);

        existing.setName(requestDTO.getName().trim());
        existing.setEmail(email);
        existing.setPhoneNumber(phoneNumber);
        existing.setBio(requestDTO.getBio().trim());
        existing.setCity(normalizeOptional(requestDTO.getCity()));
        existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        existing.setGithubInURL(gitHubUrl);
        existing.setLinkedInURL(linkedInUrl);
        existing.setSkills(resolveSkills(requestDTO.getSkills()));
        existing.setUpdatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS));

        Developer savedDeveloper = developerRepository.saveAndFlush(existing);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    @Override
    @Transactional
    public DeveloperResponseDTO updateDeveloper(Long developerId, PatchDeveloperRequestDTO requestDTO) {
        Developer existing = findDeveloperOrThrow(developerId);

        String email = requestDTO.getEmail() != null ? requestDTO.getEmail().trim() : null;
        String phoneNumber = requestDTO.getPhoneNumber() != null ? requestDTO.getPhoneNumber().trim() : null;
        String gitHubUrl = requestDTO.getGitHubUrl() != null ? normalizeOptional(requestDTO.getGitHubUrl()) : null;
        String linkedInUrl = requestDTO.getLinkedInUrl() != null ? normalizeOptional(requestDTO.getLinkedInUrl()) : null;

        validateUniqueFields(developerId, email, phoneNumber, gitHubUrl, linkedInUrl);

        if (requestDTO.getName() != null) {
            existing.setName(requestDTO.getName().trim());
        }
        if (email != null) {
            existing.setEmail(email);
        }
        if (phoneNumber != null) {
            existing.setPhoneNumber(phoneNumber);
        }
        if (requestDTO.getBio() != null) {
            existing.setBio(requestDTO.getBio().trim());
        }
        if (requestDTO.getCity() != null) {
            existing.setCity(normalizeOptional(requestDTO.getCity()));
        }
        if (requestDTO.getYearsOfExperience() != null) {
            existing.setYearsOfExperience(requestDTO.getYearsOfExperience());
        }
        if (requestDTO.getGitHubUrl() != null) {
            existing.setGithubInURL(gitHubUrl);
        }
        if (requestDTO.getLinkedInUrl() != null) {
            existing.setLinkedInURL(linkedInUrl);
        }
        if (requestDTO.getSkills() != null) {
            existing.setSkills(resolveSkills(requestDTO.getSkills()));
        }

        existing.setUpdatedAt(LocalDateTime.now().truncatedTo(ChronoUnit.MICROS));
        Developer savedDeveloper = developerRepository.saveAndFlush(existing);
        return DeveloperResponseDTO.from(savedDeveloper);
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
    }

    private void validateUniqueFields(
            Long excludeDeveloperId,
            String email,
            String phoneNumber,
            String gitHubUrl,
            String linkedInUrl
    ) {
        if (email != null) {
            boolean emailExists = excludeDeveloperId == null
                    ? developerRepository.existsByEmail(email)
                    : developerRepository.existsByEmailAndDeveloperIdNot(email, excludeDeveloperId);
            if (emailExists) {
                throw new ConflictException("A developer with email '" + email + "' already exists");
            }
        }

        if (phoneNumber != null) {
            boolean phoneExists = excludeDeveloperId == null
                    ? developerRepository.existsByPhoneNumber(phoneNumber)
                    : developerRepository.existsByPhoneNumberAndDeveloperIdNot(phoneNumber, excludeDeveloperId);
            if (phoneExists) {
                throw new ConflictException("A developer with phone number '" + phoneNumber + "' already exists");
            }
        }

        if (gitHubUrl != null) {
            boolean githubExists = excludeDeveloperId == null
                    ? developerRepository.existsByGithubInURL(gitHubUrl)
                    : developerRepository.existsByGithubInURLAndDeveloperIdNot(gitHubUrl, excludeDeveloperId);
            if (githubExists) {
                throw new ConflictException("A developer with GitHub URL '" + gitHubUrl + "' already exists");
            }
        }

        if (linkedInUrl != null) {
            boolean linkedInExists = excludeDeveloperId == null
                    ? developerRepository.existsByLinkedInURL(linkedInUrl)
                    : developerRepository.existsByLinkedInURLAndDeveloperIdNot(linkedInUrl, excludeDeveloperId);
            if (linkedInExists) {
                throw new ConflictException("A developer with LinkedIn URL '" + linkedInUrl + "' already exists");
            }
        }
    }

    private List<Skill> resolveSkills(List<String> skillNames) {
        if (skillNames == null || skillNames.isEmpty()) {
            return List.of();
        }
        Map<String, String> uniqueNames = new LinkedHashMap<>();
        for (String rawName : skillNames) {
            if (rawName != null && !rawName.isBlank()) {
                String trimmed = rawName.trim();
                uniqueNames.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
            }
        }
        List<Skill> resolved = new ArrayList<>();
        for (String skillName : uniqueNames.values()) {
            Skill skill = skillRepository.findByNameIgnoreCase(skillName)
                    .orElseGet(() -> skillRepository.save(new Skill(skillName, DEFAULT_SKILL_CATEGORY)));
            resolved.add(skill);
        }
        return resolved;
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
