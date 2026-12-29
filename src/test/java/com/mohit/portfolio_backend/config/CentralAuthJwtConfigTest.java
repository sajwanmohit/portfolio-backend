package com.mohit.portfolio_backend.config;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CentralAuthJwtConfigTest {

    private static final String ISSUER = "https://auth.example.test";
    private static RSAKey signingKey;
    private static HttpServer jwksServer;
    private static JwtDecoder decoder;

    @BeforeAll
    static void startJwksServer() throws Exception {
        signingKey = new RSAKeyGenerator(2048).keyID("portfolio-test-key").generate();
        String jwks = new JWKSet(signingKey.toPublicJWK()).toString();
        jwksServer = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        jwksServer.createContext("/jwks", exchange -> {
            byte[] body = jwks.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        jwksServer.start();

        String jwksUri = "http://localhost:" + jwksServer.getAddress().getPort() + "/jwks";
        decoder = new CentralAuthJwtConfig().jwtDecoder(
                jwksUri, ISSUER, "PORTFOLIO,portfolio-admin-web");
    }

    @AfterAll
    static void stopJwksServer() {
        jwksServer.stop(0);
    }

    @Test
    void acceptsDirectAndSsoPortfolioAudiences() throws Exception {
        assertEquals("PORTFOLIO", decoder.decode(token(ISSUER, "PORTFOLIO", Instant.now().plusSeconds(300)))
                .getAudience().get(0));
        assertEquals("portfolio-admin-web",
                decoder.decode(token(ISSUER, "portfolio-admin-web", Instant.now().plusSeconds(300)))
                        .getAudience().get(0));
    }

    @Test
    void rejectsWrongIssuer() throws Exception {
        assertThrows(JwtException.class,
                () -> decoder.decode(token("https://other.example.test", "PORTFOLIO",
                        Instant.now().plusSeconds(300))));
    }

    @Test
    void rejectsUnconfiguredAudience() throws Exception {
        assertThrows(JwtException.class,
                () -> decoder.decode(token(ISSUER, "levelup-web", Instant.now().plusSeconds(300))));
    }

    @Test
    void rejectsMultipleAudiences() throws Exception {
        SignedJWT token = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signingKey.getKeyID()).build(),
                new JWTClaimsSet.Builder(claims(ISSUER, "PORTFOLIO", Instant.now().plusSeconds(300)))
                        .audience(List.of("PORTFOLIO", "portfolio-admin-web"))
                        .build());
        token.sign(new RSASSASigner(signingKey));

        assertThrows(JwtException.class, () -> decoder.decode(token.serialize()));
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        assertThrows(JwtException.class,
                () -> decoder.decode(token(ISSUER, "PORTFOLIO", Instant.now().minusSeconds(30))));
    }

    @Test
    void rejectsTokenWithoutExpiration() throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(ISSUER)
                .subject("f7c68387-c275-4cf7-9767-e547d11132a5")
                .audience(List.of("PORTFOLIO"))
                .issueTime(Date.from(Instant.now()))
                .claim("application", "PORTFOLIO")
                .claim("roles", List.of("PORTFOLIO_ADMIN"))
                .build();
        SignedJWT token = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signingKey.getKeyID()).build(),
                claims);
        token.sign(new RSASSASigner(signingKey));

        assertThrows(JwtException.class, () -> decoder.decode(token.serialize()));
    }

    @Test
    void rejectsNonRs256SigningAlgorithm() throws Exception {
        JWTClaimsSet claims = claims(ISSUER, "PORTFOLIO", Instant.now().plusSeconds(300));
        SignedJWT token = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.HS256).keyID("portfolio-test-key").build(),
                claims);
        token.sign(new com.nimbusds.jose.crypto.MACSigner(
                "a-test-secret-long-enough-for-hs256-signatures"));

        assertThrows(JwtException.class, () -> decoder.decode(token.serialize()));
    }

    private static String token(String issuer, String audience, Instant expiresAt) throws Exception {
        SignedJWT token = new SignedJWT(
                new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signingKey.getKeyID()).build(),
                claims(issuer, audience, expiresAt));
        token.sign(new RSASSASigner(signingKey));
        return token.serialize();
    }

    private static JWTClaimsSet claims(String issuer, String audience, Instant expiresAt) {
        Instant now = Instant.now();
        return new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject("f7c68387-c275-4cf7-9767-e547d11132a5")
                .audience(List.of(audience))
                .issueTime(Date.from(now))
                .expirationTime(Date.from(expiresAt))
                .claim("application", "PORTFOLIO")
                .claim("roles", List.of("PORTFOLIO_ADMIN"))
                .build();
    }
}
