
package com.mohit.portfolio_backend.controller.Admin;

import com.mohit.portfolio_backend.dto.ProfileRequest;
import com.mohit.portfolio_backend.dto.ProfileResponse;
import com.mohit.portfolio_backend.entity.Profile;
import com.mohit.portfolio_backend.mapper.ProfileMapper;
import com.mohit.portfolio_backend.service.ProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/admin/profile")
@RequiredArgsConstructor
public class AdminProfileController {

    private final ProfileService profileService;

    @PostMapping
    public ProfileResponse saveProfile(@RequestBody ProfileRequest request) {

        log.info("Admin request received to save or update profile");

        Profile saved = profileService.saveOrUpdate(request);

        log.info("Admin profile saved or updated successfully");

        return ProfileMapper.toResponse(saved);
    }

    @GetMapping
    public ProfileResponse getProfile() {

        log.info("Admin request received to fetch profile");

        ProfileResponse response = ProfileMapper.toAdminResponse(profileService.getProfile());

        log.info("Admin profile fetched successfully");

        return response;
    }
}
