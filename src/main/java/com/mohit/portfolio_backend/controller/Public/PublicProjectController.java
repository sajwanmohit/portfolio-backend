
package com.mohit.portfolio_backend.controller.Public;

import com.mohit.portfolio_backend.dto.ProjectResponse;
import com.mohit.portfolio_backend.service.ProjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/public/projects")
@RequiredArgsConstructor
public class PublicProjectController {

    private final ProjectService projectService;

    @GetMapping
    public ResponseEntity<Page<ProjectResponse>> getProjects(
            @ParameterObject Pageable pageable,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean selected
    ) {
        log.info("Public request received to fetch projects");

        Page<ProjectResponse> result = projectService.getAllProjects(pageable, search, selected);

        log.info("Public projects fetched successfully. Total records: {}", result.getTotalElements());

        return ResponseEntity.ok().cacheControl(CacheControl.noCache()).body(result);
    }

    @GetMapping("/{id}")
    public ProjectResponse getProject(@PathVariable Long id) {

        log.info("Public request received to fetch project with id: {}", id);

        ProjectResponse response = projectService.getProject(id);

        log.info("Public project fetched successfully with id: {}", id);

        return response;
    }

}
