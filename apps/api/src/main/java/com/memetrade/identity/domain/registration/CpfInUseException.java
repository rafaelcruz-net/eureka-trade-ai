package com.memetrade.identity.domain.registration;

/**
 * The CPF of the registration is in another account, found after the account was already written: the transaction must be
 * undone (261229-cadastro-usuario BR2.5, BR4.6). It carries nothing about the CPF nor about the other account.
 */
public class CpfInUseException extends RuntimeException {

    public CpfInUseException() {
        super("The registration was not accepted");
    }
}
