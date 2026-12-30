package com.mohit.portfolio_backend.controller;

import com.mohit.portfolio_backend.config.SecurityConfig;
import com.mohit.portfolio_backend.controller.Admin.AdminProfileController;
import com.mohit.portfolio_backend.controller.Public.PublicProfileController;
import com.mohit.portfolio_backend.entity.Profile;
import com.mohit.portfolio_backend.entity.User;
import com.mohit.portfolio_backend.filter.JwtFilter;
import com.mohit.portfolio_backend.repository.UserRepository;
import com.mohit.portfolio_backend.service.ProfileService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AdminProfileController.class, PublicProfileController.class})
@Import({SecurityConfig.class, JwtFilter.class})
class AdminProfileControllerTest {

    private static final UUID CENTRAL_SUBJECT =
            UUID.fromString("f7c68387-c275-4cf7-9767-e547d11132a5");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProfileService profileService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private JwtDecoder jwtDecoder;

    @Test
    void adminTokenMapsToExistingLocalUserAndCanAccessAdminEndpoint() throws Exception {
        stubMappedToken("admin-token", mappedUser(true), "PORTFOLIO_ADMIN");
        when(profileService.getProfile()).thenReturn(Profile.builder()
                .name("Jane Doe")
                .designation("Developer")
                .about("About Jane")
                .ownerGithubProfileURL("https://github.com/jane")
                .ownerLinkedinProfileURL("https://linkedin.com/in/jane")
                .ownerEmailAddress("jane@example.com")
                .build());

        mockMvc.perform(get("/api/admin/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Jane Doe"))
                .andExpect(jsonPath("$.designation").value("Developer"));
    }

    @Test
    void ssoAdminTokenCanAccessAdministration() throws Exception {
        stubMappedTokenWithAudience("sso-admin-token", mappedUser(true),
                "portfolio-admin-web", List.of("PORTFOLIO_ADMIN"));

        mockMvc.perform(get("/api/admin/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer sso-admin-token"))
                .andExpect(status().isOk());
    }

    @Test
    void centralNonAdminRoleCannotAccessAdministration() throws Exception {
        stubMappedToken("user-token", mappedUser(true), "PORTFOLIO_USER");

        mockMvc.perform(get("/api/admin/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer user-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unmappedSubjectCannotAccessAdministration() throws Exception {
        Jwt jwt = centralJwt("unmapped-token", CENTRAL_SUBJECT, List.of("PORTFOLIO_ADMIN"));
        when(jwtDecoder.decode("unmapped-token")).thenReturn(jwt);
        when(userRepository.findAllByCentralSubject(CENTRAL_SUBJECT)).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer unmapped-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ambiguousSubjectMappingCannotAccessAdministration() throws Exception {
        stubMappedToken("ambiguous-token", mappedUser(true), "PORTFOLIO_ADMIN");
        when(userRepository.findAllByCentralSubject(CENTRAL_SUBJECT))
                .thenReturn(List.of(mappedUser(true), mappedUser(true)));

        mockMvc.perform(get("/api/admin/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer ambiguous-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void disabledLocalUserCannotAccessAdministration() throws Exception {
        stubMappedToken("disabled-token", mappedUser(false), "PORTFOLIO_ADMIN");

        mockMvc.perform(get("/api/admin/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer disabled-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidTokenCannotAccessAdministration() throws Exception {
        when(jwtDecoder.decode("invalid-token")).thenThrow(new JwtException("invalid token"));

        mockMvc.perform(get("/api/admin/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenForAnotherApplicationCannotAccessAdministration() throws Exception {
        Jwt jwt = Jwt.withTokenValue("other-app-token")
                .header("alg", "RS256")
                .subject(CENTRAL_SUBJECT.toString())
                .audience(List.of("PORTFOLIO"))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .claim("application", "LEVELUP")
                .claim("roles", List.of("PORTFOLIO_ADMIN"))
                .build();
        when(jwtDecoder.decode("other-app-token")).thenReturn(jwt);
        when(userRepository.findAllByCentralSubject(CENTRAL_SUBJECT))
                .thenReturn(List.of(mappedUser(true)));

        mockMvc.perform(get("/api/admin/profile")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer other-app-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedDirectBackendRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/admin/profile"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void formerLocalLoginEndpointIsDisabled() throws Exception {
        mockMvc.perform(post("/api/auth/login"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void explicitlyPublicEndpointNeedsNoCentralToken() throws Exception {
        mockMvc.perform(get("/api/public/profile"))
                .andExpect(status().isOk());
    }

    @Test
    void endpointsOutsidePublicAllowlistRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/not-public"))
                .andExpect(status().isUnauthorized());
    }

    private void stubMappedToken(String token, User user, String... roles) {
        stubMappedTokenWithAudience(token, user, "PORTFOLIO", List.of(roles));
    }

    private void stubMappedTokenWithAudience(String token, User user, String audience, List<String> roles) {
        when(jwtDecoder.decode(token)).thenReturn(
                centralJwt(token, CENTRAL_SUBJECT, roles, audience));
        when(userRepository.findAllByCentralSubject(CENTRAL_SUBJECT)).thenReturn(List.of(user));
    }

    private Jwt centralJwt(String token, UUID subject, List<String> roles) {
        return centralJwt(token, subject, roles, "PORTFOLIO");
    }

    private Jwt centralJwt(String token, UUID subject, List<String> roles, String audience) {
        Instant now = Instant.now();
        return Jwt.withTokenValue(token)
                .header("alg", "RS256")
                .issuer("https://auth.example.com")
                .subject(subject.toString())
                .audience(List.of(audience))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("application", "PORTFOLIO")
                .claim("roles", roles)
                .build();
    }

    private User mappedUser(boolean enabled) {
        User user = new User();
        user.setId(42L);
        user.setUsername("legacy-portfolio-user");
        user.setRole("ADMIN");
        user.setCentralSubject(CENTRAL_SUBJECT);
        user.setEnabled(enabled);
        return user;
    }
}
