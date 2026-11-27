package br.com.entregaja;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sobe um PostgreSQL real (sem Docker), executa as migrações Flyway e valida que
 * o mapeamento JPA (ddl-auto=validate) confere com o schema.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class PostgresSchemaTest {
    private static final EmbeddedPostgres POSTGRES = start();

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "postgres");
    }

    @Autowired
    DataSource dataSource;

    @Test
    void migrationsSeedAndJpaValidation() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            for (String table : new String[]{"categories", "stores", "products", "customers",
                    "customer_orders", "payments", "couriers", "deliveries",
                    "courier_positions", "audit_log"}) {
                assertThat(tableExists(connection, table)).as("tabela %s", table).isTrue();
            }
            assertThat(count(connection, "categories")).isEqualTo(17);
            assertThat(count(connection, "stores")).isEqualTo(16);
            assertThat(count(connection, "couriers")).isEqualTo(3);
            assertThat(count(connection, "customers")).isEqualTo(3);
            assertThat(count(connection, "products")).isGreaterThan(0);
        }
    }

    private static EmbeddedPostgres start() {
        try {
            return EmbeddedPostgres.builder().start();
        } catch (Exception e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private boolean tableExists(Connection connection, String table) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "select 1 from information_schema.tables where table_schema = 'public' and table_name = '"
                             + table + "'")) {
            return result.next();
        }
    }

    private long count(Connection connection, String table) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("select count(*) from " + table)) {
            result.next();
            return result.getLong(1);
        }
    }
}
