package com.mohit.portfolio_backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import com.mohit.portfolio_backend.entity.User;
import com.mohit.portfolio_backend.repository.UserRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:portfolio;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.flyway.enabled=false",
		"spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class PortfolioBackendApplicationTests {
	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private UserRepository users;
	@MockBean
	private JwtDecoder jwtDecoder;

	@Test
	void readinessIsPublicAndRequestsReceiveSafeCorrelationIds() throws Exception {
		String requestId = mockMvc.perform(get("/actuator/health/readiness")
						.header("X-Request-Id", "not a safe id"))
				.andExpect(status().isOk())
				.andReturn().getResponse().getHeader("X-Request-Id");
		assertTrue(requestId.matches("[0-9a-f-]{36}"));
	}

	@Test
	void metricsRequireMappedPortfolioAdministrator() throws Exception {
		UUID subject = UUID.randomUUID();
		User user = new User();
		user.setUsername("metrics-admin");
		user.setCentralSubject(subject);
		users.saveAndFlush(user);

		Jwt jwt = Jwt.withTokenValue("metrics-token")
				.header("alg", "RS256")
				.subject(subject.toString())
				.issuedAt(Instant.now())
				.expiresAt(Instant.now().plusSeconds(300))
				.claim("application", "PORTFOLIO")
				.claim("roles", List.of("PORTFOLIO_ADMIN"))
				.build();
		when(jwtDecoder.decode("metrics-token")).thenReturn(jwt);

		mockMvc.perform(get("/actuator/prometheus")
						.header("Authorization", "Bearer metrics-token"))
				.andExpect(status().isOk());
	}

}
