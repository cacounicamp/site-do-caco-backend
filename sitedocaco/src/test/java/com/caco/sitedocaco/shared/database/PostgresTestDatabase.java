package com.caco.sitedocaco.shared.database;

import org.springframework.test.context.DynamicPropertyRegistry;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

/**
 * O PostgreSQL dos testes, apontado por {@code TEST_POSTGRES_URL}, {@code TEST_POSTGRES_USER} e
 * {@code TEST_POSTGRES_PASSWORD}. Cada uso ganha um esquema novo, sem tocar no que já existe no banco.
 */
final class PostgresTestDatabase implements AutoCloseable {

    static final String ENABLED_BY = "TEST_POSTGRES_URL";

    private final String schema = "teste_" + UUID.randomUUID().toString().replace("-", "");

    PostgresTestDatabase() {
        execute(System.getenv(ENABLED_BY), "CREATE SCHEMA " + schema);
    }

    String url() {
        String url = System.getenv(ENABLED_BY);
        return url + (url.contains("?") ? "&" : "?") + "currentSchema=" + schema;
    }

    static String user() {
        return System.getenv("TEST_POSTGRES_USER");
    }

    static String password() {
        return System.getenv("TEST_POSTGRES_PASSWORD");
    }

    void execute(String sql) {
        execute(url(), sql);
    }

    long count(String table) {
        try (Connection connection = DriverManager.getConnection(url(), user(), password());
             var result = connection.createStatement().executeQuery("SELECT count(*) FROM " + table)) {
            result.next();
            return result.getLong(1);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Configuração de produção, trocando só o que depende de serviços externos. */
    void configure(DynamicPropertyRegistry registry) {
        registry.add("DB_URL", this::url);
        registry.add("DB_USERNAME", PostgresTestDatabase::user);
        registry.add("DB_PASSWORD", PostgresTestDatabase::password);
        registry.add("FRONTEND_URL", () -> "http://localhost:3000");
        registry.add("GOOGLE_CLIENT_ID", () -> "teste");
        registry.add("GOOGLE_CLIENT_SECRET", () -> "teste");
        registry.add("JWT_SECRET", () -> "segredo-de-teste-segredo-de-teste");
        registry.add("STORAGE_PROVIDER", () -> "local");
        registry.add("app.rate-limit.enabled", () -> "false");
    }

    @Override
    public void close() {
        execute(System.getenv(ENABLED_BY), "DROP SCHEMA " + schema + " CASCADE");
    }

    private static void execute(String url, String sql) {
        try (Connection connection = DriverManager.getConnection(url, user(), password());
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }
}
