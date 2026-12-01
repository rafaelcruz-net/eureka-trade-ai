package com.memetrade.shared.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.administration.infra.AdminProperties;
import com.memetrade.administration.infra.AdministrationConfig;
import com.memetrade.audit.infra.AuditRetentionDataSourceConfig;
import com.memetrade.audit.infra.AuditRetentionDatabaseProperties;
import com.memetrade.audit.infra.MismatchAuditDataSourceConfig;
import com.memetrade.feedback.infra.FeedbackRetentionDataSourceConfig;
import com.memetrade.riskcontrol.infra.RiskRetentionDataSourceConfig;
import com.zaxxer.hikari.HikariDataSource;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mock.env.MockEnvironment;

/**
 * 261201-mainnet-beta-launch U1 (SP-17, NFR2.2, NFR2.5): the URL of {@code application.yml} takes the TLS parameters
 * from {@code DB_URL_PARAMS} only, and the five derived pools (kill switch lock, audit retention, mismatch audit,
 * feedback retention, risk retention) inherit the effective URL of the main pool. No pool connects: every one is built
 * with {@code initializationFailTimeout = -1} and closed at the end.
 */
@Tag("u1")
class DerivedDataSourcesUrlTest {

    private static final String CLOUD_PARAMS = "?sslmode=verify-full&sslrootcert=/app/rds/global-bundle.pem";
    private static final String CLOUD_URL = "jdbc:postgresql://127.0.0.1:1/memetrade" + CLOUD_PARAMS;

    private final List<HikariDataSource> pools = new ArrayList<>();

    @AfterEach
    void closePools() {
        pools.forEach(HikariDataSource::close);
    }

    @Test
    void withoutTheVariableTheLocalUrlIsTheSameAsBefore() throws IOException {
        assertThat(applicationUrl(Map.of())).isEqualTo("jdbc:postgresql://localhost:5432/memetrade");
    }

    @Test
    void theVariableAppendsTheTlsParametersWithoutChangingHostPortOrName() throws IOException {
        Map<String, Object> cloud = Map.of(
                "DB_HOST", "memetrade.abc.us-east-1.rds.amazonaws.com",
                "DB_PORT", "5432",
                "DB_NAME", "memetrade",
                "DB_URL_PARAMS", CLOUD_PARAMS);

        String url = applicationUrl(cloud);

        assertThat(url)
                .isEqualTo("jdbc:postgresql://memetrade.abc.us-east-1.rds.amazonaws.com:5432/memetrade" + CLOUD_PARAMS);
        org.assertj.core.api.Assertions.assertThatCode(() -> DatabaseTls.check(url, true))
                .doesNotThrowAnyException();
    }

    @Test
    void everyDerivedPoolUsesTheEffectiveUrlOfTheMainPool() throws ReflectiveOperationException {
        DataSourceProperties main = new DataSourceProperties();
        main.setUrl(CLOUD_URL);
        main.setUsername("memetrade_app");
        main.setPassword("secret");

        Map<String, Object> derived = new LinkedHashMap<>();
        derived.put("kill switch lock", new AdministrationConfig().applyLock(main, new AdminProperties(null)));
        derived.put(
                "audit retention",
                new AuditRetentionDataSourceConfig()
                        .auditRetentionDataSource(main, new AuditRetentionDatabaseProperties("retention", "x")));
        derived.put(
                "mismatch audit",
                new MismatchAuditDataSourceConfig()
                        .mismatchAuditDataSource(
                                main,
                                new MockEnvironment()
                                        .withProperty(MismatchAuditDataSourceConfig.POOL_SIZE_PROPERTY, "1"),
                                new SimpleMeterRegistry()));
        derived.put(
                "feedback retention",
                new FeedbackRetentionDataSourceConfig().feedbackRetentionDataSource(main, "retention", "x"));
        derived.put(
                "risk retention", new RiskRetentionDataSourceConfig().riskRetentionDataSource(main, "retention", "x"));

        assertThat(derived).hasSize(5);
        for (Map.Entry<String, Object> entry : derived.entrySet()) {
            HikariDataSource pool = pool(entry.getValue());
            pools.add(pool);
            assertThat(pool.getJdbcUrl()).as(entry.getKey()).isEqualTo(CLOUD_URL);
        }
    }

    /** The URL of the main application.yml, resolved with the given variables as the only other property source. */
    private static String applicationUrl(Map<String, Object> variables) throws IOException {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().addFirst(new MapPropertySource("variables", variables));
        for (PropertySource<?> source :
                new YamlPropertySourceLoader().load("application.yml", new ClassPathResource("application.yml"))) {
            environment.getPropertySources().addLast(source);
        }
        return environment.getProperty("spring.datasource.url");
    }

    private static HikariDataSource pool(Object holder) throws ReflectiveOperationException {
        Field field = holder.getClass().getDeclaredField("pool");
        field.setAccessible(true);
        return (HikariDataSource) field.get(holder);
    }
}
