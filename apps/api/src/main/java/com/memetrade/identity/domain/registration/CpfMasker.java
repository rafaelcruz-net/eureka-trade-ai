package com.memetrade.identity.domain.registration;

import java.util.UUID;

/**
 * Port of the mask of a stored CPF (261229-cadastro-usuario U6, BR4.3, SD-4): every answer that shows a CPF gets it
 * here. It exists with the registration on or off and never fails: one CPF that cannot be read never hides the other
 * data of the person nor the other rows of a list.
 */
@FunctionalInterface
public interface CpfMasker {

    /** The mask of a CPF that cannot be read. */
    String FULL_MASK = "***.***.***-**";

    /** {@code ***.123.456-**}, or {@link #FULL_MASK} when the stored value cannot be read. */
    String mask(UUID accountId, ProtectedCpf cpf);
}
