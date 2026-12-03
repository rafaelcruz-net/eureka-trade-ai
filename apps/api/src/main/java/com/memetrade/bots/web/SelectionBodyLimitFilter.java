package com.memetrade.bots.web;

import com.memetrade.shared.config.ProcessRole;
import com.memetrade.shared.error.ApiException;
import com.memetrade.shared.error.ErrorCode;
import com.memetrade.shared.web.FilterOrder;
import com.memetrade.shared.web.PayloadTooLargeException;
import com.memetrade.shared.web.ProblemWriter;
import com.memetrade.shared.web.RequestPaths;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 261201-bot-delete-discovery U1 (security-design.md SD-3, NFR3.6): the byte limit of {@code PUT
 * /api/v1/bots/{botId}/selection} and {@code PUT /api/v1/bots/{botId}/draft} ({@code memetrade.web.selection-body-limit},
 * 16 384 by default). A declared {@code Content-Length} above it is {@code 413 PAYLOAD_TOO_LARGE} without reading the
 * body; any other body (a {@code chunked} one included) is read through a counter that fails at the first byte past the
 * limit, wherever it is read (the mode guard or the JSON parser), so nothing reaches the domain. Runs after the
 * authentication, so a call without a session is 401 first.
 */
@Component
@Order(FilterOrder.SELECTION_BODY_LIMIT)
@ProcessRole(ProcessRole.Kind.API)
public class SelectionBodyLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(SelectionBodyLimitFilter.class);
    private static final Pattern LIMITED = Pattern.compile("^/api/v1/bots/[^/]+/(selection|draft)$");

    private final ProblemWriter problems;
    private final long limit;

    public SelectionBodyLimitFilter(
            ProblemWriter problems, @Value("${memetrade.web.selection-body-limit:16384}") long limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("memetrade.web.selection-body-limit must be positive");
        }
        this.problems = problems;
        this.limit = limit;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"PUT".equals(request.getMethod())
                || !LIMITED.matcher(RequestPaths.normalized(request)).matches();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getContentLengthLong() > limit) {
            refuse(response);
            return;
        }
        try {
            chain.doFilter(new Limited(request, limit), response);
        } catch (PayloadTooLargeException tooLarge) {
            // Read by a filter before the controller (the mode guard caches the body): answered here.
            if (response.isCommitted()) {
                throw tooLarge;
            }
            refuse(response);
        }
    }

    private void refuse(HttpServletResponse response) throws IOException {
        log.info("Request body above the selection limit refused: limit={}", limit);
        problems.write(response, new ApiException(ErrorCode.PAYLOAD_TOO_LARGE, "Request body is too large."));
    }

    /** The request with its body read through {@link CountingStream}. */
    static final class Limited extends HttpServletRequestWrapper {

        private final long limit;
        private ServletInputStream stream;

        Limited(HttpServletRequest request, long limit) {
            super(request);
            this.limit = limit;
        }

        @Override
        public ServletInputStream getInputStream() throws IOException {
            if (stream == null) {
                stream = new CountingStream(super.getInputStream(), limit);
            }
            return stream;
        }

        @Override
        public BufferedReader getReader() throws IOException {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }
    }

    /** Fails with {@link PayloadTooLargeException} as soon as more than {@code limit} bytes were read. */
    static final class CountingStream extends ServletInputStream {

        private final ServletInputStream delegate;
        private final long limit;
        private long read;

        CountingStream(ServletInputStream delegate, long limit) {
            this.delegate = delegate;
            this.limit = limit;
        }

        @Override
        public int read() throws IOException {
            int value = delegate.read();
            if (value >= 0) {
                count(1);
            }
            return value;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            int n = delegate.read(buffer, offset, length);
            if (n > 0) {
                count(n);
            }
            return n;
        }

        private void count(int n) throws PayloadTooLargeException {
            read += n;
            if (read > limit) {
                throw new PayloadTooLargeException(limit);
            }
        }

        @Override
        public boolean isFinished() {
            return delegate.isFinished();
        }

        @Override
        public boolean isReady() {
            return delegate.isReady();
        }

        @Override
        public void setReadListener(ReadListener listener) {
            delegate.setReadListener(listener);
        }
    }
}
