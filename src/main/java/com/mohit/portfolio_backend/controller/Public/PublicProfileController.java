
package com.mohit.portfolio_backend.controller.Public;

import com.mohit.portfolio_backend.dto.ProfileResponse;
import com.mohit.portfolio_backend.entity.Profile;
import com.mohit.portfolio_backend.mapper.ProfileMapper;
import com.mohit.portfolio_backend.service.ProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/public/profile")
@RequiredArgsConstructor
public class PublicProfileController {

    private final ProfileService profileService;

    @GetMapping
    public ProfileResponse getProfile() {

        log.info("Public request received to fetch profile");

        Profile profile = profileService.getProfile();

        if (profile != null) {
            log.info("Public profile fetched successfully");
            return ProfileMapper.toResponse(profile);
        }

        log.warn("Public profile not found");

        return null;
    }
}
