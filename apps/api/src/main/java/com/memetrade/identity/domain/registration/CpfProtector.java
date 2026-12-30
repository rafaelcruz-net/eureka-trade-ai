package com.memetrade.identity.domain.registration;

import java.util.UUID;

/**
 * Port of the encryption of the CPF (261229-cadastro-usuario BR3.1 to BR3.3, SD-3). No operation gives the 11 digits
 * back.
 */
public interface CpfProtector {

    /** Encrypts and marks a CPF for one account; the same CPF never gives the same encrypted value twice. */
    ProtectedCpf protect(UUID accountId, Cpf cpf);

    /**
     * The mask {@code ***.123.456-**} of a stored CPF.
     *
     * @throws CpfUnreadableException when the value was changed, belongs to another account, was made with another key or
     *     carries an unknown version
     */
    String masked(UUID accountId, byte[] encrypted, int keyVersion);
}
