package com.memetrade.waitlist;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.net.URI;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** One call of the request for an invite; each test changes only what it checks. */
final class WaitlistCalls {

    static final String ROUTE = "/api/v1/waitlist/requests";
    static final String SITE = "http://localhost:3002";

    private String path = ROUTE;
    private String origin = SITE;
    private String peer = "203.0.113.7";
    private String forwardedFor;
    private String key = UUID.randomUUID().toString();
    private String body = "{}";
    private String contentType = MediaType.APPLICATION_JSON_VALUE;
    private String authorization;

    static WaitlistCalls email(String email) {
        return new WaitlistCalls().body("{\"email\":\"" + email + "\"}");
    }

    WaitlistCalls body(String value) {
        body = value;
        return this;
    }

    WaitlistCalls path(String value) {
        path = value;
        return this;
    }

    WaitlistCalls origin(String value) {
        origin = value;
        return this;
    }

    WaitlistCalls from(String address) {
        peer = address;
        return this;
    }

    WaitlistCalls forwardedFor(String value) {
        forwardedFor = value;
        return this;
    }

    WaitlistCalls key(String value) {
        key = value;
        return this;
    }

    WaitlistCalls contentType(String value) {
        contentType = value;
        return this;
    }

    WaitlistCalls authorization(String value) {
        authorization = value;
        return this;
    }

    MockHttpServletResponse send(MockMvc mvc) throws Exception {
        MockHttpServletRequestBuilder request = post(URI.create(path)).with(servlet -> {
            servlet.setRemoteAddr(peer);
            return servlet;
        });
        if (body != null) {
            request.content(body);
        }
        if (contentType != null) {
            request.contentType(contentType);
        }
        header(request, "Origin", origin);
        header(request, "Idempotency-Key", key);
        header(request, "X-Forwarded-For", forwardedFor);
        header(request, "Authorization", authorization);
        return mvc.perform(request).andReturn().getResponse();
    }

    private static void header(MockHttpServletRequestBuilder request, String name, String value) {
        if (value != null) {
            request.header(name, value);
        }
    }
}
