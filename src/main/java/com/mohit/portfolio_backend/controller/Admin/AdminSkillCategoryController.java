
package com.mohit.portfolio_backend.controller.Admin;

import com.mohit.portfolio_backend.entity.SkillCategory;
import com.mohit.portfolio_backend.repository.SkillCategoryRepository;
import com.mohit.portfolio_backend.repository.SkillRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/admin/skill-categories")
@RequiredArgsConstructor
public class AdminSkillCategoryController {

    private final SkillCategoryRepository repository;
    private final SkillRepository skillRepository;

    @PostMapping
    public SkillCategory create(@RequestBody SkillCategory category) {

        log.info("Admin request received to create skill category");

        SkillCategory savedCategory = repository.save(category);

        log.info("Skill category created successfully with id: {}", savedCategory.getId());

        return savedCategory;
    }

    @GetMapping
    public List<SkillCategory> getAll() {

        log.info("Admin request received to fetch all skill categories");

        List<SkillCategory> categories = repository.findAll();

        log.info("Successfully fetched {} skill categories", categories.size());

        return categories;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {

        log.info("Admin request received to delete skill category with id: {}", id);

        // Check if category exists
        if (!repository.existsById(id)) {
            log.warn("Skill category deletion failed: category not found with id: {}", id);
            return ResponseEntity.notFound().build();
        }

        // Check if any skill is using this category
        if (skillRepository.existsByCategoryId(id)) {
            log.warn("Skill category deletion rejected: skills are still assigned to category id: {}", id);
            return ResponseEntity
                    .badRequest()
                    .body("Cannot delete category. Skills are still assigned.");
        }

        // Safe delete
        repository.deleteById(id);

        log.info("Skill category deleted successfully with id: {}", id);

        return ResponseEntity.noContent().build();
    }
}
