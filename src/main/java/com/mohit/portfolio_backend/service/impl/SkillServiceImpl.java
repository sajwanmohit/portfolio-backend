
package com.mohit.portfolio_backend.service.impl;

import com.mohit.portfolio_backend.dto.SkillRequest;
import com.mohit.portfolio_backend.dto.SkillResponse;
import com.mohit.portfolio_backend.entity.Skill;
import com.mohit.portfolio_backend.entity.SkillCategory;
import com.mohit.portfolio_backend.mapper.SkillMapper;
import com.mohit.portfolio_backend.repository.SkillCategoryRepository;
import com.mohit.portfolio_backend.repository.SkillRepository;
import com.mohit.portfolio_backend.service.SkillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SkillServiceImpl implements SkillService {

    private final SkillRepository skillRepository;
    private final SkillCategoryRepository categoryRepository;

    @Override
    public SkillResponse create(SkillRequest request) {

        log.info("Creating new skill");

        SkillCategory category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new RuntimeException("Category not found"));

        Skill skill = SkillMapper.toEntity(request, category);

        Skill savedSkill = skillRepository.save(skill);

        log.info("Skill created successfully with id: {}", savedSkill.getId());

        return SkillMapper.toResponse(savedSkill);
    }

    @Override
    public SkillResponse update(Long id, SkillRequest request) {

        log.info("Updating skill with id: {}", id);

        Skill skill = skillRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Skill not found"));

        SkillCategory category = categoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new RuntimeException("Category not found"));

        SkillMapper.updateEntity(skill, request, category);

        Skill updatedSkill = skillRepository.save(skill);

        log.info("Skill updated successfully with id: {}", id);

        return SkillMapper.toResponse(updatedSkill);
    }

    @Override
    public void delete(Long id) {

        log.info("Deleting skill with id: {}", id);

        skillRepository.deleteById(id);

        log.info("Skill deleted successfully with id: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SkillResponse> getAll() {

        log.info("Fetching all skills");

        List<SkillResponse> skills = skillRepository.findAll()
                .stream()
                .map(SkillMapper::toResponse).toList();

        log.info("Successfully fetched {} skills", skills.size());

        return skills;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SkillResponse> getAll(int page, int size) {

        log.info("Fetching skills with pagination. Page: {}, Size: {}", page, size);

        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());

        Page<SkillResponse> skills = skillRepository.findAll(pageable)
                .map(SkillMapper::toResponse);

        log.info("Successfully fetched skills. Total records: {}", skills.getTotalElements());

        return skills;
    }
}
