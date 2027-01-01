package com.memetrade.identity.infra.cpf;

import com.memetrade.identity.domain.registration.CpfMasker;
import com.memetrade.identity.domain.registration.ProtectedCpf;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What both masks do with a CPF that cannot be read (261229-cadastro-usuario U6, NFR8.10, NFR10.3): one warning with the
 * internal id of the account and the version of the key, so the runbook can tell one damaged value from a wrong key.
 */
final class UnreadableCpf {

    private static final Logger LOG = LoggerFactory.getLogger(UnreadableCpf.class);

    private UnreadableCpf() {}

    static String covered(UUID accountId, ProtectedCpf cpf) {
        LOG.warn("A stored CPF cannot be read: accountId={}, keyVersion={}", accountId, cpf.keyVersion());
        return CpfMasker.FULL_MASK;
    }
}
