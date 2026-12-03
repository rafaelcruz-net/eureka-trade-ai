package com.memetrade.shared.web;

import java.io.IOException;

/**
 * 261201-bot-delete-discovery U1 (security-design.md SD-3, NFR3.6): a request body went past its byte limit while it
 * was read. It is an {@link IOException} so it leaves the reader (a filter or the JSON parser) unchanged; the filter
 * that set the limit, or the controller advice through the cause chain, answers {@code 413 PAYLOAD_TOO_LARGE}. Nothing
 * reaches the domain, because the body was never fully read.
 */
public class PayloadTooLargeException extends IOException {

    private final long limit;

    public PayloadTooLargeException(long limit) {
        super("The request body is above " + limit + " bytes");
        this.limit = limit;
    }

    public long limit() {
        return limit;
    }

    /** The first {@link PayloadTooLargeException} in the cause chain of {@code failure}, or {@code null}. */
    public static PayloadTooLargeException in(Throwable failure) {
        Throwable current = failure;
        int depth = 0;
        while (current != null && depth < 16) {
            if (current instanceof PayloadTooLargeException tooLarge) {
                return tooLarge;
            }
            current = current.getCause();
            depth++;
        }
        return null;
    }
}
