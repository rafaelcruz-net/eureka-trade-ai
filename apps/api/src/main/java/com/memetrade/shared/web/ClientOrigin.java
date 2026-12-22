package com.memetrade.shared.web;

import jakarta.servlet.http.HttpServletRequest;

/**
 * The address a request comes from, for the per-origin limits of a module that may not depend on the identity module
 * (261221-site-comercial U1, SD-2). The one implementation is the resolver of identity, which trusts the forwarded-for
 * header only when the direct peer is a trusted proxy.
 */
public interface ClientOrigin {

    /** The address as text; never written to a log, a metric or an answer. */
    String resolve(HttpServletRequest request);
}
