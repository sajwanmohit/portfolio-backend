
package com.mohit.portfolio_backend.controller.Admin;

import com.mohit.portfolio_backend.dto.SkillRequest;
import com.mohit.portfolio_backend.dto.SkillResponse;
import com.mohit.portfolio_backend.service.SkillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/admin/skills")
@RequiredArgsConstructor
public class AdminSkillController {

    private final SkillService skillService;

    @PostMapping
    public SkillResponse create(@RequestBody SkillRequest request) {

        log.info("Admin request received to create skill");

        SkillResponse response = skillService.create(request);

        log.info("Skill created successfully");

        return response;
    }

    @PutMapping("/{id}")
    public SkillResponse update(
            @PathVariable Long id,
            @RequestBody SkillRequest request
    ) {
        log.info("Admin request received to update skill with id: {}", id);

        SkillResponse response = skillService.update(id, request);

        log.info("Skill updated successfully with id: {}", id);

        return response;
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {

        log.info("Admin request received to delete skill with id: {}", id);

        skillService.delete(id);

        log.info("Skill deleted successfully with id: {}", id);
    }

    @GetMapping
    public Page<SkillResponse> getAll(@RequestParam(defaultValue = "0") int page,
                                      @RequestParam(defaultValue = "10") int size) {

        log.info("Admin request received to fetch skills. Page: {}, Size: {}", page, size);

        Page<SkillResponse> skills = skillService.getAll(page, size);

        log.info("Successfully fetched skills. Total records: {}", skills.getTotalElements());

        return skills;
    }
}
