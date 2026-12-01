package com.memetrade.architecture.clientip;

import jakarta.servlet.http.HttpServletRequest;

/** Test-only sample for ArchitectureTest: a class outside the resolver that reads the direct peer (must fail). */
public final class DirectPeerReadingSample {

    private DirectPeerReadingSample() {}

    public static String clientOf(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}
