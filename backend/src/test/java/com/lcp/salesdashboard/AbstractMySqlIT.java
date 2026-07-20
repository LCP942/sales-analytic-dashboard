package com.lcp.salesdashboard;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;

/**
 * Base class for persistence integration tests. Persistence is never tested against an
 * in-memory or emulated database, so dialect, type and constraint mismatches surface in
 * tests instead of in production.
 * <p>
 * By default a single, reusable MySQL container (same major version as production) is
 * started once on class load and shared across every test class — the classic "singleton
 * container" pattern, torn down by Ryuk at JVM exit.
 * <p>
 * If the environment variable {@code TEST_MYSQL_URL} is set, tests reuse that already-running
 * MySQL instead of starting a container. This is the escape hatch for environments where the
 * Docker daemon is reachable by the CLI but not by Testcontainers' Java client (e.g. some
 * Docker Desktop / named-pipe setups): start a throwaway MySQL with the Docker CLI and point
 * the tests at it.
 */
public abstract class AbstractMySqlIT {

    private static final String EXTERNAL_URL = System.getenv("TEST_MYSQL_URL");
    private static final MySQLContainer<?> MYSQL;

    static {
        if (EXTERNAL_URL == null) {
            MYSQL = new MySQLContainer<>("mysql:8.4");
            MYSQL.start();
        } else {
            MYSQL = null;
        }
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        if (MYSQL != null) {
            registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
            registry.add("spring.datasource.username", MYSQL::getUsername);
            registry.add("spring.datasource.password", MYSQL::getPassword);
        } else {
            registry.add("spring.datasource.url", () -> EXTERNAL_URL);
            registry.add("spring.datasource.username", () -> envOrDefault("TEST_MYSQL_USER", "dashboard"));
            registry.add("spring.datasource.password", () -> envOrDefault("TEST_MYSQL_PASSWORD", "dashboard"));
        }
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return value != null ? value : fallback;
    }
}
