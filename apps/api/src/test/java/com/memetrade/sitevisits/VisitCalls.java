package com.memetrade.sitevisits;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.net.URI;
import java.util.UUID;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** One call of the count of visits, as the site makes it; each test changes only what it checks. */
final class VisitCalls {

    static final String ROUTE = "/api/v1/site/visits";
    static final String SITE = "http://localhost:3002";
    static final String BROWSER =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/140.0.0.0";
    static final String ROBOT = "Mozilla/5.0 (compatible; Googlebot/2.1)";

    private String path = ROUTE;
    private String origin = SITE;
    private String peer = "203.0.113.7";
    private String key = UUID.randomUUID().toString();
    private String browser = BROWSER;
    private String body;
    private String authorization;

    VisitCalls path(String value) {
        path = value;
        return this;
    }

    VisitCalls origin(String value) {
        origin = value;
        return this;
    }

    VisitCalls from(String address) {
        peer = address;
        return this;
    }

    VisitCalls key(String value) {
        key = value;
        return this;
    }

    VisitCalls browser(String value) {
        browser = value;
        return this;
    }

    VisitCalls body(String value) {
        body = value;
        return this;
    }

    VisitCalls authorization(String value) {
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
        header(request, "Origin", origin);
        header(request, "Idempotency-Key", key);
        header(request, "User-Agent", browser);
        header(request, "Authorization", authorization);
        return mvc.perform(request).andReturn().getResponse();
    }

    private static void header(MockHttpServletRequestBuilder request, String name, String value) {
        if (value != null) {
            request.header(name, value);
        }
    }
}
