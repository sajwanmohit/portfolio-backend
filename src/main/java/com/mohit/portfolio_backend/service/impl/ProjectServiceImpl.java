
package com.mohit.portfolio_backend.service.impl;

import com.mohit.portfolio_backend.dto.ProjectRequest;
import com.mohit.portfolio_backend.dto.ProjectResponse;
import com.mohit.portfolio_backend.entity.Project;
import com.mohit.portfolio_backend.exception.ResourceNotFoundException;
import com.mohit.portfolio_backend.repository.ProjectRepository;
import com.mohit.portfolio_backend.service.ProjectService;
import com.mohit.portfolio_backend.mapper.ProjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;

    @Override
    public ProjectResponse createProject(ProjectRequest request) {

        log.info("Creating new project");

        Project project = ProjectMapper.toEntity(request);

        Project saved = projectRepository.save(project);

        log.info("Project created successfully with id: {}", saved.getId());

        return ProjectMapper.toResponse(saved);
    }

    @Override
    public Page<ProjectResponse> getAllProjects(Pageable pageable, String search, Boolean selected) {

        log.info("Fetching projects with pagination");

        Page<Project> page;

        if (Boolean.TRUE.equals(selected)) {
            log.debug("Fetching selected projects");
            page = projectRepository.findByIsSelectedTrue(pageable);
        } else if (search != null && !search.isBlank()) {
            log.debug("Searching projects by title");
            page = projectRepository.findByTitleContainingIgnoreCase(search, pageable);
        } else {
            log.debug("Fetching all projects");
            page = projectRepository.findAll(pageable);
        }

        log.info("Projects fetched successfully. Total records: {}", page.getTotalElements());

        return page.map(ProjectMapper::toResponse);
    }

    @Override
    public ProjectResponse getProject(Long id) {

        log.info("Fetching project with id: {}", id);

        ProjectResponse response = projectRepository.findById(id)
                .map(ProjectMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        log.info("Project fetched successfully with id: {}", id);

        return response;
    }

    @Override
    public ProjectResponse updateProject(Long id, ProjectRequest request) {

        log.info("Updating project with id: {}", id);

        Project project = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));

        ProjectMapper.updateEntity(project, request);

        Project updatedProject = projectRepository.save(project);

        log.info("Project updated successfully with id: {}", id);

        return ProjectMapper.toResponse(updatedProject);
    }

    @Override
    public void deleteProject(Long id) {

        log.info("Deleting project with id: {}", id);

        projectRepository.deleteById(id);

        log.info("Project deleted successfully with id: {}", id);
    }
}
