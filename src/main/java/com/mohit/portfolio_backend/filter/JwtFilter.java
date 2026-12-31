
package com.mohit.portfolio_backend.filter;

import com.mohit.portfolio_backend.entity.User;
import com.mohit.portfolio_backend.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    private final JwtDecoder jwtDecoder;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                Jwt jwt = jwtDecoder.decode(authHeader.substring(7));
                authenticateMappedUser(jwt);
            } catch (JwtException | IllegalArgumentException exception) {
                log.warn("JWT authentication failed: {}", exception.getMessage());
                SecurityContextHolder.clearContext();
            }
        } else if (authHeader != null) {
            log.warn("Invalid Authorization header format");
            SecurityContextHolder.clearContext();
        }

        chain.doFilter(request, response);
    }

    private void authenticateMappedUser(Jwt jwt) {

        log.debug("Processing JWT authentication for Portfolio application");

        if (!"PORTFOLIO".equals(jwt.getClaims().get("application"))) {
            log.debug("JWT authentication skipped: application claim is not valid for Portfolio");
            return;
        }

        String subject = jwt.getSubject();
        if (subject == null) {
            log.debug("JWT authentication skipped: subject claim is missing");
            return;
        }

        UUID centralSubject;
        try {
            centralSubject = UUID.fromString(subject);
        } catch (IllegalArgumentException exception) {
            log.warn("JWT authentication skipped: invalid subject format");
            return;
        }

        if (!centralSubject.toString().equals(subject)) {
            log.debug("JWT authentication skipped: subject UUID format is not canonical");
            return;
        }

        List<User> matchingUsers = userRepository.findAllByCentralSubject(centralSubject);
        if (matchingUsers.size() != 1) {
            log.warn("JWT authentication failed: expected exactly one mapped user, found: {}",
                    matchingUsers.size());
            return;
        }

        User user = matchingUsers.get(0);
        if (!user.isEnabled()) {
            log.warn("JWT authentication failed: mapped user account is disabled");
            return;
        }

        Object rolesClaim = jwt.getClaims().get("roles");
        if (!(rolesClaim instanceof List<?> roles) || roles.stream().anyMatch(role -> !(role instanceof String))) {
            log.warn("JWT authentication failed: roles claim is missing or invalid");
            return;
        }

        List<SimpleGrantedAuthority> authorities = roles.contains("PORTFOLIO_ADMIN")
                ? List.of(new SimpleGrantedAuthority("PORTFOLIO_ADMIN"))
                : List.of();

        PortfolioPrincipal principal = new PortfolioPrincipal(user.getId(), centralSubject, user.getUsername());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, authorities));

        log.info("JWT authentication completed successfully");
    }
}
