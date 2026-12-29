package com.mohit.portfolio_backend.migration;

import org.flywaydb.core.Flyway;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CentralAuthMigrationTest {

    @Test
    void addsIdentityMappingWithoutChangingExistingIdsOrBusinessRows() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("CREATE TABLE users (id BIGINT PRIMARY KEY, username VARCHAR(255), "
                + "password VARCHAR(255), role VARCHAR(255))");
        jdbc.execute("CREATE TABLE projects (id BIGINT PRIMARY KEY, title VARCHAR(255))");
        jdbc.update("INSERT INTO users (id, username, password, role) VALUES (42, 'legacy-user', 'hash', 'ADMIN')");
        jdbc.update("INSERT INTO users (id, username, password, role) VALUES (43, 'unmapped-user', 'hash', 'USER')");
        jdbc.update("INSERT INTO projects (id, title) VALUES (7, 'existing project')");

        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load()
                .migrate();

        assertEquals(42L, jdbc.queryForObject(
                "SELECT id FROM users WHERE username = 'legacy-user'", Long.class));
        assertEquals(43L, jdbc.queryForObject(
                "SELECT id FROM users WHERE username = 'unmapped-user'", Long.class));
        assertEquals(7L, jdbc.queryForObject("SELECT id FROM projects", Long.class));
        assertTrue(jdbc.queryForObject("SELECT enabled FROM users WHERE id = 42", Boolean.class));
        assertNull(jdbc.queryForObject(
                "SELECT central_subject FROM users WHERE id = 42", UUID.class));

        UUID subject = UUID.fromString("f7c68387-c275-4cf7-9767-e547d11132a5");
        jdbc.update("UPDATE users SET central_subject = ? WHERE id = 42", subject);
        assertThrows(DuplicateKeyException.class,
                () -> jdbc.update("UPDATE users SET central_subject = ? WHERE id = 43", subject));
        assertEquals(subject,
                jdbc.queryForObject("SELECT central_subject FROM users WHERE id = 42", UUID.class));
    }
}
