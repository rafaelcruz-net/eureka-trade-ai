package com.memetrade.identity.infra;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.sql.SQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * The reads of the standing of an account that failed, in the api and in the worker, from zero
 * (261229-cadastro-usuario U4, NFR10.4, OD-1, OD-2). The log line has the class of the error and the place, never the
 * account nor the message of the database.
 */
@Component
public class AccountStandingFailures {

    static final String METRIC = "memetrade.account.standing.failures";

    private static final Logger LOG = LoggerFactory.getLogger(AccountStandingFailures.class);

    private final Counter failures;

    public AccountStandingFailures(MeterRegistry registry) {
        this.failures = Counter.builder(METRIC)
                .description("Reads of the standing of an account that failed")
                .register(registry);
    }

    void record(String place, RuntimeException failure) {
        failures.increment();
        LOG.warn(
                "Account standing could not be read: place={}, error={}, sqlState={}",
                place,
                failure.getClass().getSimpleName(),
                sqlState(failure));
    }

    /** The class of the error as PostgreSQL gives it: 55P03 is a long wait for the lock, 08001 a database out of reach. */
    private static String sqlState(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException database && database.getSQLState() != null) {
                return database.getSQLState();
            }
        }
        return "none";
    }
}
