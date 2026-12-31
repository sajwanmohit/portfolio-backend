
package com.mohit.portfolio_backend.service.impl;

import com.mohit.portfolio_backend.dto.ProfileRequest;
import com.mohit.portfolio_backend.entity.Profile;
import com.mohit.portfolio_backend.mapper.ProfileMapper;
import com.mohit.portfolio_backend.repository.ProfileRepository;
import com.mohit.portfolio_backend.service.ProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private final ProfileRepository profileRepository;

    @Override
    public Profile getProfile() {

        log.debug("Fetching profile from database");

        Profile profile = profileRepository.findAll()
                .stream()
                .findFirst()
                .orElse(null);

        if (profile != null) {
            log.info("Profile retrieved successfully");
        } else {
            log.warn("No profile found in database");
        }

        return profile;
    }

    @Override
    public Profile saveOrUpdate(ProfileRequest request) {

        log.info("Processing profile save or update operation");

        Profile profile = profileRepository.findAll()
                .stream()
                .findFirst()
                .orElse(null);

        if (profile == null) {
            log.info("No existing profile found. Creating a new profile");
            profile = ProfileMapper.toEntity(request);
        } else {
            log.info("Existing profile found. Updating profile");
            ProfileMapper.update(profile, request);
        }

        Profile savedProfile = profileRepository.save(profile);

        log.info("Profile saved successfully");

        return savedProfile;
    }
}
