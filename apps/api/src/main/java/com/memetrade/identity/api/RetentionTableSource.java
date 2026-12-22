package com.memetrade.identity.api;

import java.util.List;

/**
 * J5 (contract-summary.md): the source of the retention table that L1 shows in the privacy policy (BR1.8). Identity
 * owns the port and consumes it, and says which version of the legal texts it shows, because a row may be part of the
 * policy only from a version on (261221-site-comercial U2, BR3.3). The default implementation returns the table that
 * version declares in the legal catalog. Another module (Privacy) registers its own implementation, which then wins:
 * the default is registered only when no other bean of this type exists.
 */
public interface RetentionTableSource {

    /**
     * The rows of the table of one version of the legal texts, for example {@code v4}, in display order and immutable;
     * empty only when that version is legacy and declares none.
     */
    List<RetentionItem> itemsOf(String termsVersion);
}
