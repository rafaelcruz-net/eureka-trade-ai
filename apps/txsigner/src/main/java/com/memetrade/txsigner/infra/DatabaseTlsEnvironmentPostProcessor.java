package com.memetrade.txsigner.infra;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/**
 * 261201-mainnet-beta-launch U1 (SP-17, NFR2.1, NFR2.2): applies {@link DatabaseTls} once the environment is resolved
 * and before any bean, {@code DataSource} or Liquibase exists. Registered in {@code META-INF/spring.factories}, so the
 * TxSigner and the {@code txsigner-migrate} run (profile {@code migrate}, ended by {@link MigrationExit}) both pass
 * through it.
 *
 * <ul>
 *   <li>profile {@code production}: {@code MEMETRADE_DB_TLS_REQUIRED} must be present and {@code true};
 *   <li>any other profile: the variable decides, absent meaning not required (local Compose and CI, NFR2.5).
 * </ul>
 *
 * The effective {@code spring.datasource.url} is read from the environment, never from a constant (NFR2.2).
 */
public class DatabaseTlsEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    static final String URL_PROPERTY = "spring.datasource.url";

    /** A migration may connect through its own URL; when set, it follows the same rule. */
    static final String LIQUIBASE_URL_PROPERTY = "spring.liquibase.url";

    static final String PRODUCTION_PROFILE = "production";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        boolean required = required(environment);
        DatabaseTls.check(environment.getProperty(URL_PROPERTY), required);
        String liquibaseUrl = environment.getProperty(LIQUIBASE_URL_PROPERTY);
        if (liquibaseUrl != null && !liquibaseUrl.isBlank()) {
            DatabaseTls.check(liquibaseUrl, required);
        }
    }

    /** After the config data post-processor, so the application files and the active profiles are already in. */
    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }

    /**
     * @throws IllegalStateException when the variable is not {@code true} in production or is neither true nor false
     */
    static boolean required(Environment environment) {
        boolean production = environment.acceptsProfiles(Profiles.of(PRODUCTION_PROFILE));
        String value = environment.getProperty(DatabaseTls.REQUIRED_VARIABLE);
        boolean absent = value == null || value.isBlank();
        if (!absent && !"true".equalsIgnoreCase(value.strip()) && !"false".equalsIgnoreCase(value.strip())) {
            throw new IllegalStateException(DatabaseTls.REQUIRED_VARIABLE + " must be true or false");
        }
        boolean required = !absent && "true".equalsIgnoreCase(value.strip());
        if (production && !required) {
            throw new IllegalStateException(DatabaseTls.REQUIRED_VARIABLE
                    + " must be set to true in the production profile: the cloud connects to the database only"
                    + " with sslmode=verify-full. The process does not start.");
        }
        return required;
    }
}
