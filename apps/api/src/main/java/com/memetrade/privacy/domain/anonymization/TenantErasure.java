package com.memetrade.privacy.domain.anonymization;

import java.util.UUID;

/**
 * 261201-bot-delete-discovery U1 (NFR3.9, security-design.md SD-6): one erasure port of a module that owns rows tied to
 * the tenant of the anonymized account (the cycle selection records of the decision module, the creation facts of the
 * bots module). Called in the transaction of the anonymization; the privacy module never touches those tables.
 */
@FunctionalInterface
public interface TenantErasure {

    int eraseTenant(UUID tenantId);
}
