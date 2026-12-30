package com.memetrade.shared.web;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * The request of a public route with its body read through a counter that stops at the first byte beyond the limit
 * (261221-site-comercial SD-1; shared since 261229-cadastro-usuario). Going past it is a {@link
 * PayloadTooLargeException} and a body the caller cut is a {@link BrokenBodyException}, both answered by the gate of
 * the route.
 */
public final class LimitedBodyRequest extends HttpServletRequestWrapper {

    private final int limit;
    private ServletInputStream stream;

    public LimitedBodyRequest(HttpServletRequest request, int limit) {
        super(request);
        this.limit = limit;
    }

    /** A form with parts: the dispatcher would try to read it and answer an error of the server, not a refusal. */
    public static boolean announcesParts(HttpServletRequest request) {
        String type = request.getContentType();
        return type != null && type.toLowerCase(Locale.ROOT).startsWith("multipart/");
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

    private static final class CountingStream extends ServletInputStream {

        private final ServletInputStream delegate;
        private final int limit;
        private long read;

        CountingStream(ServletInputStream delegate, int limit) {
            this.delegate = delegate;
            this.limit = limit;
        }

        @Override
        public int read() throws IOException {
            int value;
            try {
                value = delegate.read();
            } catch (IOException broken) {
                throw new BrokenBodyException(broken);
            }
            if (value >= 0) {
                count(1);
            }
            return value;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            // Never asks for more than one byte beyond the limit, whatever the size of the buffer.
            long allowed = limit - read + 1;
            int count;
            try {
                count = delegate.read(buffer, offset, (int) Math.min(length, allowed));
            } catch (IOException broken) {
                throw new BrokenBodyException(broken);
            }
            if (count > 0) {
                count(count);
            }
            return count;
        }

        private void count(int bytes) throws PayloadTooLargeException {
            read += bytes;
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
