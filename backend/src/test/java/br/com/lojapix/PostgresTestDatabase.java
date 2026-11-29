package br.com.lojapix;

import java.util.UUID;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;

final class PostgresTestDatabase {
    private PostgreSQLContainer container;

    void configure(DynamicPropertyRegistry registry) {
        String url = System.getenv("TEST_DB_URL");
        String username = System.getenv("TEST_DB_USER");
        String password = System.getenv("TEST_DB_PASSWORD");

        if (url == null || url.isBlank()) {
            container = new PostgreSQLContainer("postgres:17.12");
            container.start();
            url = container.getJdbcUrl();
            username = container.getUsername();
            password = container.getPassword();
        }

        String schema = "test_" + UUID.randomUUID().toString().replace("-", "");
        String jdbcUrl = url + (url.contains("?") ? "&" : "?") + "currentSchema=" + schema;
        String dbUser = username;
        String dbPassword = password;
        registry.add("spring.datasource.url", () -> jdbcUrl);
        registry.add("spring.datasource.username", () -> dbUser);
        registry.add("spring.datasource.password", () -> dbPassword);
        registry.add("spring.flyway.default-schema", () -> schema);
    }

    void stop() {
        if (container != null) {
            container.stop();
        }
    }
}
