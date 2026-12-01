package com.memetrade.txsigner.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.memetrade.txsigner.TxSignerApplication;
import java.util.concurrent.atomic.AtomicInteger;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.Banner;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.SpringFactoriesLoader;
import org.springframework.mock.env.MockEnvironment;

/**
 * 261201-mainnet-beta-launch U1 (SP-17): NFR2.1, NFR2.2, NFR2.4 and NFR6.3 in the TxSigner. Real start-ups without a
 * database: the TxSigner (production) and the txsigner-migrate run (profile migrate) refuse a URL without verify-full
 * before any bean, DataSource or Liquibase.
 */
@ExtendWith(OutputCaptureExtension.class)
class DatabaseTlsEnvironmentPostProcessorTest {

    private static final String PLAIN = "jdbc:postgresql://127.0.0.1:1/memetrade?currentSchema=txsigner";
    private static final String LOCAL_URL = "--spring.datasource.url=" + PLAIN;
    private static final String CLOUD_URL =
            "--spring.datasource.url=" + PLAIN + "&sslmode=verify-full&sslrootcert=/app/rds/global-bundle.pem";
    private static final String WEAK_URL_WITH_PASSWORD =
            "--spring.datasource.url=" + PLAIN + "&password=secret&sslmode=require";

    private static final AtomicInteger DATA_SOURCES = new AtomicInteger();

    @BeforeEach
    void reset() {
        DATA_SOURCES.set(0);
    }

    @Test
    void theProcessorIsRegisteredInSpringFactories() {
        assertThat(SpringFactoriesLoader.loadFactoryNames(
                        EnvironmentPostProcessor.class, getClass().getClassLoader()))
                .contains(DatabaseTlsEnvironmentPostProcessor.class.getName());
    }

    /** NFR2.1, NFR6.3: the TxSigner in production refuses a weak URL before any bean (and before the KMS checks). */
    @Test
    void productionWithAWeakUrlFailsBeforeAnyBean(CapturedOutput output) {
        assertThatThrownBy(() -> txSigner("production", WEAK_URL_WITH_PASSWORD, "--MEMETRADE_DB_TLS_REQUIRED=true"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sslmode parameter of the database URL must be verify-full");
        assertThat(output.getAll()).doesNotContain("secret").doesNotContain("127.0.0.1:1");
    }

    /** NFR2.1: the txsigner-migrate run (profile migrate) refuses a weak URL before Liquibase and MigrationExit. */
    @Test
    void theMigrationRunFailsBeforeLiquibaseWithAWeakUrl(CapturedOutput output) {
        assertThatThrownBy(() -> txSigner("migrate", WEAK_URL_WITH_PASSWORD, "--MEMETRADE_DB_TLS_REQUIRED=true"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must be verify-full");
        assertThat(output.getAll()).doesNotContain("secret");
    }

    @Test
    void productionWithoutTheVariableFails() {
        assertThatThrownBy(() -> start("production", CLOUD_URL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("MEMETRADE_DB_TLS_REQUIRED must be set to true in the production profile");
        assertThat(DATA_SOURCES).hasValue(0);
    }

    /** NFR2.5: locally and in the CI the variable is absent and the plain URL starts (here up to the DataSource). */
    @Test
    void aLocalStartWithoutTheVariablePasses() {
        try (ConfigurableApplicationContext context = start("default", LOCAL_URL)) {
            assertThat(context.getBean(DataSource.class)).isNotNull();
            assertThat(DATA_SOURCES).hasValue(1);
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
    void aSeparateLiquibaseUrlFollowsTheSameRule() {
        assertThatThrownBy(() -> start(
                        "migrate", CLOUD_URL, "--spring.liquibase.url=" + PLAIN, "--MEMETRADE_DB_TLS_REQUIRED=true"))
                .hasMessageContaining("no sslmode parameter");
        assertThat(DATA_SOURCES).hasValue(0);
    }

    @Test
    void aValueOtherThanTrueOrFalseIsRefused() {
        assertThatThrownBy(() -> DatabaseTlsEnvironmentPostProcessor.required(
                        new MockEnvironment().withProperty("MEMETRADE_DB_TLS_REQUIRED", "1")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("MEMETRADE_DB_TLS_REQUIRED must be true or false");
        MockEnvironment production = new MockEnvironment();
        production.setActiveProfiles("production");
        assertThatThrownBy(() -> DatabaseTlsEnvironmentPostProcessor.required(production))
                .hasMessageContaining("must be set to true in the production profile");
    }

    private static ConfigurableApplicationContext txSigner(String profile, String... args) {
        return new SpringApplicationBuilder(TxSignerApplication.class)
                .web(WebApplicationType.NONE)
                .bannerMode(Banner.Mode.OFF)
                .profiles(profile)
                .run(args);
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
