package com.memetrade.bots.domain;

/**
 * 261201-bot-delete-discovery U2 (entities.md DeletionKind; BR7.1, C5): what a deletion would do now, shown by the list
 * and the screen of the bot so the dialog opens the right variant. Computed at read time and never stored; the
 * deletion checks everything again under the lock of the bot.
 */
public enum DeletionKind {
    /** BR1.3: "Apagar o rascunho", without undo. */
    HARD_DELETE,
    /** BR2.1: "Excluir", with the undo. */
    MARK,
    /** BR1.2, BR1.4: "Ainda não dá para excluir". */
    REFUSED
}
