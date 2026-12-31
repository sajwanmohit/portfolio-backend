
package com.mohit.portfolio_backend.controller.Public;

import com.mohit.portfolio_backend.dto.SkillResponse;
import com.mohit.portfolio_backend.service.SkillService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/public/skills")
@RequiredArgsConstructor
public class PublicSkillController {

    private final SkillService service;

    @GetMapping
    public List<SkillResponse> getAll() {

        log.info("Public request received to fetch all skills");

        List<SkillResponse> skills = service.getAll();

        log.info("Public skills fetched successfully. Total records: {}", skills.size());

        return skills;
    }
}
