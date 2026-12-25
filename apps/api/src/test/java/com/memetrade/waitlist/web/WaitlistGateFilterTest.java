package com.memetrade.waitlist.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.testsupport.MutableClock;
import com.memetrade.waitlist.infra.WaitlistProperties;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerMapping;

/** 261221-site-comercial U1, Step 12 (SD-1, SD-4, OD-1): what the gate reads, counts and passes on. */
class WaitlistGateFilterTest {

    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final WaitlistIpLimiter limiter = new WaitlistIpLimiter(5, new MutableClock());
    private final AtomicInteger bytesRead = new AtomicInteger();

    @Test
    void everyResultExistsWithZeroFromTheStart() {
        filter(true);

        for (String outcome : new String[] {"accepted", "ip_limit", "mode", "key", "format", "failure"}) {
            assertThat(counted(outcome)).as(outcome).isZero();
        }
        assertThat(registry.find("waitlist_requests_total").counters()).hasSize(6);
    }

    @Test
    void withTheSwitchOffNothingIsReadCountedOrPassedOn() throws Exception {
        MockHttpServletResponse response = call(filter(false), request(10, false), failingChain());

        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(bytesRead).hasValue(0);
        assertThat(limiter.trackedOrigins()).isZero();
        assertThat(total()).isZero();
    }

    @Test
    void aDeclaredSizeAboveTheLimitIsRefusedWithoutReading() throws Exception {
        MockHttpServletResponse response = call(filter(true), request(1025, true), failingChain());

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(bytesRead).hasValue(0);
        assertThat(counted("format")).isEqualTo(1);
    }

    @Test
    void withoutADeclaredSizeTheReadStopsAtTheFirstByteBeyondTheLimit() throws Exception {
        MockHttpServletResponse response = call(filter(true), request(50_000, false), readingChain(202));

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(bytesRead).hasValue(1025);
        assertThat(counted("format")).isEqualTo(1);
    }

    @Test
    void aBodyOfExactlyTheLimitPasses() throws Exception {
        assertThat(call(filter(true), request(1024, true), readingChain(202)).getStatus())
                .isEqualTo(202);
        assertThat(call(filter(true), request(1024, false), readingChain(202)).getStatus())
                .isEqualTo(202);
    }

    @Test
    void theResultFollowsTheAnswerAndWhoGaveIt() throws Exception {
        WaitlistGateFilter filter = filter(true);

        call(filter, request(1, true), answering(202, true));
        call(filter, request(1, true), answering(400, false));
        call(filter, request(1, true), answering(400, true));
        call(filter, request(1, true), answering(403, false));
        call(filter, request(1, true), answering(503, true));
        call(filter, request(1, true), failingChain());

        assertThat(counted("accepted")).isEqualTo(1);
        assertThat(counted("key")).isEqualTo(1);
        assertThat(counted("format")).isEqualTo(1);
        assertThat(counted("mode")).isEqualTo(1);
        assertThat(counted("failure")).isEqualTo(1);
        assertThat(counted("ip_limit")).isEqualTo(1);
        assertThat(total()).isEqualTo(6);
    }

    /** Anyone may send these without a session, so neither may count as a failure of the api (it would fire an alarm). */
    @Test
    void aFormWithPartsAndABodyThatBreaksAreRefusedAsTheFormat() throws Exception {
        MockHttpServletRequest form = request(0, true);
        form.setContentType("Multipart/form-data");
        assertThat(call(filter(true), form, failingChain()).getStatus()).isEqualTo(400);

        MockHttpServletRequest broken = new MockHttpServletRequest("POST", WaitlistGateFilter.ROUTE) {
            @Override
            public ServletInputStream getInputStream() {
                return new ServletInputStream() {
                    @Override
                    public int read() throws IOException {
                        throw new IOException("cut");
                    }

                    @Override
                    public boolean isFinished() {
                        return false;
                    }

                    @Override
                    public boolean isReady() {
                        return true;
                    }

                    @Override
                    public void setReadListener(ReadListener listener) {
                        throw new UnsupportedOperationException();
                    }
                };
            }
        };
        MockHttpServletResponse refused = call(filter(true), broken, readingChain(202));

        assertThat(refused.getStatus()).isEqualTo(400);
        assertThat(refused.getContentAsString()).contains("VALIDATION_FAILED").doesNotContain("cut");
        assertThat(counted("format")).isEqualTo(2);
        assertThat(counted("failure")).isZero();
    }

    @Test
    void anExceptionIsAFailureAndGoesOnToTheContainer() {
        FilterChain broken = (request, response) -> {
            throw new IllegalStateException("broken");
        };

        assertThatThrownBy(() -> call(filter(true), request(1, true), broken))
                .isInstanceOf(IllegalStateException.class);
        assertThat(counted("failure")).isEqualTo(1);
    }

    @Test
    void theWaitIsRoundedUpToAtLeastOneSecond() throws Exception {
        MutableClock clock = new MutableClock();
        WaitlistGateFilter filter = new WaitlistGateFilter(
                enabled(true),
                new WaitlistIpLimiter(1, clock),
                request -> "203.0.113.7",
                new WaitlistRouteMetrics(registry),
                new ProblemWriter(new ObjectMapper()));
        call(filter, request(1, true), answering(202, true));
        clock.advance(Duration.ofMillis(59_800));

        MockHttpServletResponse refused = call(filter, request(1, true), failingChain());

        assertThat(refused.getStatus()).isEqualTo(429);
        assertThat(refused.getHeader("Retry-After")).isEqualTo("1");
    }

    @Test
    void otherMethodsAndPathsAreNotTouched() throws Exception {
        MockHttpServletRequest get = new MockHttpServletRequest("GET", WaitlistGateFilter.ROUTE);
        MockHttpServletRequest other = new MockHttpServletRequest("POST", "/api/v1/feedback");

        assertThat(call(filter(false), get, answering(202, true)).getStatus()).isEqualTo(202);
        assertThat(call(filter(false), other, answering(202, true)).getStatus()).isEqualTo(202);
    }

    private WaitlistGateFilter filter(boolean enabled) {
        return new WaitlistGateFilter(
                enabled(enabled),
                limiter,
                request -> "203.0.113.7",
                new WaitlistRouteMetrics(registry),
                new ProblemWriter(new ObjectMapper()));
    }

    private static WaitlistProperties enabled(boolean enabled) {
        return new WaitlistProperties(enabled, null, null, null, null);
    }

    private double counted(String outcome) {
        return registry.get("waitlist_requests_total")
                .tag("outcome", outcome)
                .counter()
                .count();
    }

    private double total() {
        return registry.find("waitlist_requests_total").counters().stream()
                .mapToDouble(io.micrometer.core.instrument.Counter::count)
                .sum();
    }

    private static MockHttpServletResponse call(
            WaitlistGateFilter filter, MockHttpServletRequest request, FilterChain chain) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, chain);
        return response;
    }

    private static FilterChain failingChain() {
        return (request, response) -> {
            throw new AssertionError("the request must not go on");
        };
    }

    private static FilterChain readingChain(int status) {
        return (request, response) -> {
            request.getInputStream().readAllBytes();
            ((jakarta.servlet.http.HttpServletResponse) response).setStatus(status);
        };
    }

    private static FilterChain answering(int status, boolean byTheController) {
        return (request, response) -> {
            if (byTheController) {
                request.setAttribute(HandlerMapping.BEST_MATCHING_HANDLER_ATTRIBUTE, "handler");
            }
            ((jakarta.servlet.http.HttpServletResponse) response).setStatus(status);
        };
    }

    /** A request whose body counts the bytes taken from it. */
    private MockHttpServletRequest request(int size, boolean declared) {
        ByteArrayInputStream body = new ByteArrayInputStream(new byte[size]);
        return new MockHttpServletRequest("POST", WaitlistGateFilter.ROUTE) {
            @Override
            public long getContentLengthLong() {
                return declared ? size : -1;
            }

            @Override
            public ServletInputStream getInputStream() {
                return new ServletInputStream() {
                    @Override
                    public int read() {
                        int value = body.read();
                        if (value >= 0) {
                            bytesRead.incrementAndGet();
                        }
                        return value;
                    }

                    @Override
                    public boolean isFinished() {
                        return body.available() == 0;
                    }

                    @Override
                    public boolean isReady() {
                        return true;
                    }

                    @Override
                    public void setReadListener(ReadListener listener) {
                        throw new UnsupportedOperationException();
                    }
                };
            }
        };
    }
}
