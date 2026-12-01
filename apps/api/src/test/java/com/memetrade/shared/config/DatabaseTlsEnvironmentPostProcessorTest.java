package com.memetrade.shared.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.MemetradeApplication;
import com.memetrade.ops.MigrationRunner;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.Banner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.SpringFactoriesLoader;
import org.springframework.mock.env.MockEnvironment;

/**
 * 261201-mainnet-beta-launch U1 (SP-17): NFR2.1, NFR2.2, NFR2.4 and NFR6.3. Real start-ups through
 * {@code SpringApplicationBuilder}, without a database: a refused start fails before any {@code DataSource} exists.
 */
@Tag("u1")
@ExtendWith(OutputCaptureExtension.class)
class DatabaseTlsEnvironmentPostProcessorTest {

    private static final String LOCAL_URL = "--spring.datasource.url=jdbc:postgresql://127.0.0.1:1/memetrade";
    private static final String CLOUD_URL = "--spring.datasource.url=jdbc:postgresql://127.0.0.1:1/memetrade"
            + "?sslmode=verify-full&sslrootcert=/app/rds/global-bundle.pem";
    private static final String WEAK_URL_WITH_PASSWORD =
            "--spring.datasource.url=jdbc:postgresql://127.0.0.1:1/memetrade" + "?password=secret&sslmode=require";

    private static final AtomicInteger DATA_SOURCES = new AtomicInteger();

    @BeforeEach
    void reset() {
        DATA_SOURCES.set(0);
    }

    @Test
    void theProcessorIsRegisteredInSpringFactories() {
        assertThat(SpringFactoriesLoader.loadFactoryNames(
                        org.springframework.boot.env.EnvironmentPostProcessor.class,
                        getClass().getClassLoader()))
                .contains(DatabaseTlsEnvironmentPostProcessor.class.getName());
    }

    /** NFR2.1, NFR6.3: the API (and the worker) refuse a URL without verify-full before any bean. */
    @Test
    void productionWithAWeakUrlFailsBeforeAnyBean(CapturedOutput output) {
        assertThatThrownBy(() -> new SpringApplicationBuilder(MemetradeApplication.class)
                        .web(WebApplicationType.NONE)
                        .bannerMode(Banner.Mode.OFF)
                        .profiles("production", "worker")
                        .run(WEAK_URL_WITH_PASSWORD, "--MEMETRADE_DB_TLS_REQUIRED=true"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sslmode parameter of the database URL must be verify-full");
        // NFR2.4: neither the exception nor the start-up log has the password or the URL.
        assertThat(output.getAll()).doesNotContain("secret").doesNotContain("127.0.0.1:1");
    }

    /** NFR2.1: in production the variable is mandatory, so a task definition without it never starts. */
    @Test
    void productionWithoutTheVariableFails() {
        assertThatThrownBy(() -> start("production", CLOUD_URL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MEMETRADE_DB_TLS_REQUIRED must be set to true in the production profile");
        assertThatThrownBy(() -> start("production", CLOUD_URL, "--MEMETRADE_DB_TLS_REQUIRED=false"))
                .hasMessageContaining("must be set to true in the production profile");
        assertThat(DATA_SOURCES).hasValue(0);
    }

    /** NFR2.1: the db-migrate entry point (profile migrate) refuses a weak URL before Liquibase or the DataSource. */
    @Test
    void theMigrationRunnerFailsBeforeLiquibaseWithAWeakUrl(CapturedOutput output) {
        assertThatThrownBy(() -> MigrationRunner.migrate(WEAK_URL_WITH_PASSWORD, "--MEMETRADE_DB_TLS_REQUIRED=true"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be verify-full");
        assertThat(output.getAll()).doesNotContain("secret");
    }

    /** NFR2.5: locally and in the CI the variable is absent and the plain URL starts (here up to the DataSource). */
    @Test
    void aLocalStartWithoutTheVariablePasses() {
        try (ConfigurableApplicationContext context = start("default", LOCAL_URL)) {
            assertThat(context.getBean(DataSource.class)).isNotNull();
            assertThat(context.getEnvironment().getProperty("spring.datasource.url"))
                    .isEqualTo("jdbc:postgresql://127.0.0.1:1/memetrade");
        }
    }

    @Test
    void productionWithTheCloudUrlAndTheVariablePasses() {
        try (ConfigurableApplicationContext context =
                start("production", CLOUD_URL, "--MEMETRADE_DB_TLS_REQUIRED=true")) {
            assertThat(context.getBean(DataSource.class)).isNotNull();
        }
    }

    @Test
    void theVariableAlsoTurnsTheRuleOnOutsideProduction() {
        assertThatThrownBy(() -> start("migrate", LOCAL_URL, "--MEMETRADE_DB_TLS_REQUIRED=true"))
                .hasMessageContaining("no sslmode parameter");
        assertThat(DATA_SOURCES).hasValue(0);
    }

    @Test
    void aSeparateLiquibaseUrlFollowsTheSameRule() {
        assertThatThrownBy(() -> start(
                        "migrate",
                        CLOUD_URL,
                        "--spring.liquibase.url=jdbc:postgresql://127.0.0.1:1/memetrade",
                        "--MEMETRADE_DB_TLS_REQUIRED=true"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("no sslmode parameter");
        assertThat(DATA_SOURCES).hasValue(0);
    }

    @Test
    void aValueOtherThanTrueOrFalseIsRefused() {
        MockEnvironment environment = new MockEnvironment().withProperty("MEMETRADE_DB_TLS_REQUIRED", "yes");

        assertThatThrownBy(() -> DatabaseTlsEnvironmentPostProcessor.required(environment))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("MEMETRADE_DB_TLS_REQUIRED must be true or false");
        assertThat(DatabaseTlsEnvironmentPostProcessor.required(
                        new MockEnvironment().withProperty("MEMETRADE_DB_TLS_REQUIRED", " TRUE ")))
                .isTrue();
        assertThat(DatabaseTlsEnvironmentPostProcessor.required(new MockEnvironment()))
                .isFalse();
    }

    private static ConfigurableApplicationContext start(String profile, String... args) {
        return new SpringApplicationBuilder(DataSourceOnly.class)
                .web(WebApplicationType.NONE)
                .bannerMode(Banner.Mode.OFF)
                .profiles(profile)
                .run(args);
    }

    /** Only the DataSource auto-configuration (the pool is lazy: nothing connects) and a counter of DataSources. */
    @Configuration(proxyBeanMethods = false)
    @ImportAutoConfiguration(DataSourceAutoConfiguration.class)
    static class DataSourceOnly {

        @Bean
        static BeanPostProcessor dataSourceCounter() {
            return new BeanPostProcessor() {
                @Override
                public Object postProcessAfterInitialization(Object bean, String beanName) {
                    if (bean instanceof DataSource) {
                        DATA_SOURCES.incrementAndGet();
                    }
                    return bean;
                }
            };
        }
    }
}
