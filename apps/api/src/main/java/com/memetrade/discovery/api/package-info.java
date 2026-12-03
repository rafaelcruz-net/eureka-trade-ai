/**
 * Public interface of the Discovery module (261201-bot-delete-discovery U1, ADR-001): the default filter of the
 * automatic discovery ({@link com.memetrade.discovery.api.DefaultFilterQuery}), read by the worker at the start of a
 * cycle and by the api for the screens. Other modules depend only on this package; {@code domain} and {@code infra}
 * are internal.
 */
package com.memetrade.discovery.api;
