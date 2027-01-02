package com.mohit.portfolio_backend.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ServiceAssertionVerifierTest {
    private static final String ISSUER = "api-gateway";
    private static final String AUDIENCE = "portfolio-backend";
    private static final String TARGET = "/api/admin/projects?page=2";
    private static final byte[] BODY = "{\"title\":\"work\"}".getBytes(StandardCharsets.UTF_8);

    private KeyPair keyPair;
    private MemoryReplayStore replayStore;
    private ServiceAssertionVerifier verifier;

    @BeforeEach
    void setUp() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keyPair = generator.generateKeyPair();
        replayStore = new MemoryReplayStore();
        String publicKey = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
        verifier = new ServiceAssertionVerifier(
                AUDIENCE, ISSUER, "test-key=" + publicKey, true, Duration.ofSeconds(15),
                Duration.ofSeconds(2), replayStore);
    }

    @Test
    void refusesRequiredAssertionEnforcementWithoutTrustedGatewayKeys() {
        assertThrows(IllegalStateException.class, () -> new ServiceAssertionVerifier(
                AUDIENCE, ISSUER, "", true, Duration.ofSeconds(15),
                Duration.ofSeconds(2), replayStore));
    }

    @Test
    void acceptsBoundAssertionOnlyOnce() throws Exception {
        String tokenId = UUID.randomUUID().toString();
        replayStore.register(tokenId, ISSUER, AUDIENCE, Duration.ofSeconds(15));
        String token = token(tokenId, keyPair);
        MockHttpServletRequest request = request();

        assertTrue(verifier.verify(token, request, BODY));
        assertFalse(verifier.verify(token, request, BODY));
    }

    @Test
    void rejectsChangedMethodTargetBodyAndUntrustedSignature() throws Exception {
        String tokenId = UUID.randomUUID().toString();
        replayStore.register(tokenId, ISSUER, AUDIENCE, Duration.ofSeconds(15));
        String token = token(tokenId, keyPair);
        MockHttpServletRequest request = request();

        assertFalse(verifier.verify(token, request, "{\"title\":\"tampered\"}".getBytes(StandardCharsets.UTF_8)));
        request.setMethod("PUT");
        assertFalse(verifier.verify(token, request, BODY));
        request.setMethod("POST");
        request.setQueryString("page=3");
        assertFalse(verifier.verify(token, request, BODY));
        request.setQueryString("page=2");

        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        String forged = token(tokenId, generator.generateKeyPair());
        assertFalse(verifier.verify(forged, request, BODY));
    }

    @Test
    void rejectsDirectApiRequestsWithoutAServiceAssertion() throws Exception {
        ServiceAssertionFilter filter = new ServiceAssertionFilter(
                org.mockito.Mockito.mock(org.springframework.beans.factory.ObjectProvider.class), true, 1024);
        MockHttpServletResponse response = new MockHttpServletResponse();
        java.util.concurrent.atomic.AtomicBoolean reachedController = new java.util.concurrent.atomic.AtomicBoolean();

        filter.doFilter(request(), response, (servletRequest, servletResponse) ->
                reachedController.set(true));

        org.junit.jupiter.api.Assertions.assertEquals(401, response.getStatus());
        assertFalse(reachedController.get());
    }

    @Test
    void returnsServiceUnavailableWhenReplayProtectionIsUnavailable() throws Exception {
        ServiceAssertionReplayStore unavailableStore = new ServiceAssertionReplayStore() {
            @Override
            public boolean register(String tokenId, String issuer, String audience, Duration ttl) {
                return true;
            }

            @Override
            public boolean consume(String tokenId, String issuer, String audience) {
                throw new ReplayProtectionUnavailableException(new IllegalStateException("Redis unavailable"));
            }
        };
        String publicKey = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
        ServiceAssertionVerifier verifier = new ServiceAssertionVerifier(
                AUDIENCE, ISSUER, "test-key=" + publicKey, true, Duration.ofSeconds(15),
                Duration.ofSeconds(2), unavailableStore);
        String token = token(UUID.randomUUID().toString(), keyPair);
        MockHttpServletRequest request = request();
        request.setContent(BODY);
        request.addHeader("X-Service-Assertion", token);

        org.springframework.beans.factory.ObjectProvider<ServiceAssertionVerifier> verifierProvider =
                org.mockito.Mockito.mock(org.springframework.beans.factory.ObjectProvider.class);
        org.mockito.Mockito.when(verifierProvider.getIfAvailable()).thenReturn(verifier);
        MockHttpServletResponse response = new MockHttpServletResponse();

        new ServiceAssertionFilter(verifierProvider, true, 1024)
                .doFilter(request, response, (servletRequest, servletResponse) -> {
                    throw new AssertionError("The request must fail closed when replay protection is unavailable");
                });

        assertEquals(503, response.getStatus());
    }

    private static MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod("POST");
        request.setRequestURI("/api/admin/projects");
        request.setQueryString("page=2");
        request.setContentType("application/json");
        return request;
    }

    private static String token(String tokenId, KeyPair keyPair) throws Exception {
        Instant now = Instant.now();
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .audience(AUDIENCE)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(15)))
                .jwtID(tokenId)
                .claim("http_method", "POST")
                .claim("http_target", TARGET)
                .claim("content_type", "application/json")
                .claim("content_encoding", "")
                .claim("body_sha256", java.util.HexFormat.of().formatHex(
                        java.security.MessageDigest.getInstance("SHA-256").digest(BODY)))
                .build();
        SignedJWT jwt = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test-key")
                        .type(JOSEObjectType.JWT).build(), claims);
        jwt.sign(new RSASSASigner((java.security.interfaces.RSAPrivateKey) keyPair.getPrivate()));
        return jwt.serialize();
    }

    private static final class MemoryReplayStore implements ServiceAssertionReplayStore {
        private final Set<String> pending = new HashSet<>();

        @Override
        public boolean register(String tokenId, String issuer, String audience, Duration ttl) {
            return pending.add(ticket(tokenId, issuer, audience));
        }

        @Override
        public boolean consume(String tokenId, String issuer, String audience) {
            return pending.remove(ticket(tokenId, issuer, audience));
        }

        private static String ticket(String tokenId, String issuer, String audience) {
            return tokenId + "|" + issuer + "|" + audience;
        }
    }
}
