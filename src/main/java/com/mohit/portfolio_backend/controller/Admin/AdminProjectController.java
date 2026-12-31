
package com.mohit.portfolio_backend.controller.Admin;

import com.mohit.portfolio_backend.dto.ProjectRequest;
import com.mohit.portfolio_backend.dto.ProjectResponse;
import com.mohit.portfolio_backend.service.ProjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@Slf4j
@RestController
@RequestMapping("/api/admin/projects")
@RequiredArgsConstructor
public class AdminProjectController {

    private final ProjectService projectService;

    @PostMapping
    public ProjectResponse createProject(@Valid @RequestBody ProjectRequest request) {

        log.info("Admin request received to create project");

        ProjectResponse response = projectService.createProject(request);

        log.info("Project created successfully");

        return response;
    }

    @GetMapping
    public Page<ProjectResponse> getAllProjects(
            @RequestParam(required = false) String search,
            Pageable pageable
    ) {
        log.info("Admin request received to fetch projects");

        Page<ProjectResponse> projects = projectService.getAllProjects(pageable, search, null);

        log.info("Admin projects fetched successfully. Total records: {}", projects.getTotalElements());

        return projects;
    }

    @PutMapping("/{id}")
    public ProjectResponse updateProject(
            @PathVariable Long id,
            @RequestBody ProjectRequest project
    ) {
        log.info("Admin request received to update project with id: {}", id);

        ProjectResponse response = projectService.updateProject(id, project);

        log.info("Project updated successfully with id: {}", id);

        return response;
    }

    @DeleteMapping("/{id}")
    public void deleteProject(@PathVariable Long id) {

        log.info("Admin request received to delete project with id: {}", id);

        projectService.deleteProject(id);

        log.info("Project deleted successfully with id: {}", id);
    }
}
