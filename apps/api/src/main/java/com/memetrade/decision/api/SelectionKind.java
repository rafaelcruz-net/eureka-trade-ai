package com.memetrade.decision.api;

/**
 * How a bot chooses its tokens (261201-bot-delete-discovery U1, entities.md BotSelection): the default filter
 * ({@link #DISCOVERY}), filters of its own ({@link #CUSTOM_RULES}) or an explicit list of mints ({@link #TOKENS}). The
 * same values in Java, JSON and the database.
 */
public enum SelectionKind {
    DISCOVERY,
    CUSTOM_RULES,
    TOKENS
}
