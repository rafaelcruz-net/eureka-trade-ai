package com.memetrade.identity.domain.registration;

/** A stored CPF failed its authentication (BR3.1). It carries neither the value nor the original cause (SD-3). */
public class CpfUnreadableException extends RuntimeException {

    public CpfUnreadableException() {
        super("The stored CPF cannot be read.");
    }
}
