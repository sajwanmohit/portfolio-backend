
package com.mohit.portfolio_backend.controller.Public;

import com.mohit.portfolio_backend.entity.Profile;
import com.mohit.portfolio_backend.service.ProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/public/site-settings")
@RequiredArgsConstructor
public class SiteSettingsController {

    private final ProfileService profileService;

    @GetMapping
    public Profile getSettings() {

        log.info("Public request received to fetch site settings");

        Profile settings = profileService.getProfile();

        log.info("Public site settings fetched successfully");

        return settings;
    }
}
