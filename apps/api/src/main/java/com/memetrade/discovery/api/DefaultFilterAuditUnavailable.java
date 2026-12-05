package com.memetrade.discovery.api;

/**
 * 261201-bot-delete-discovery U5 (BR3.1, NFR3.7): the event {@code DEFAULT_FILTER_VERSION_CREATED} could not be written
 * in the transaction of the version; the version is rolled back with it and the route answers {@code 503}.
 */
public class DefaultFilterAuditUnavailable extends RuntimeException {

    public DefaultFilterAuditUnavailable(Throwable cause) {
        super("The audit of the new version of the default filter could not be written", cause);
    }
}
