package com.shop.billing.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.io.InputStream;

/**
 * Enforces a hard 1MB limit on request body size.
 *
 * FIX: The old implementation checked Content-Length header only, which returns
 * -1 for chunked transfer encoding — allowing arbitrarily large payloads.
 *
 * This version wraps the InputStream and actually counts bytes as they are read.
 * The limit is enforced regardless of whether Content-Length is present.
 *
 * Also backed by Tomcat settings in application.properties:
 *   server.tomcat.max-http-form-post-size=1MB
 *   spring.servlet.multipart.max-request-size=1MB
 */
@Slf4j
public class RequestSizeLimitFilter extends OncePerRequestFilter {

    private static final long MAX_BYTES = 1024 * 1024; // 1 MB

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        // Fast path: if Content-Length is present and already over limit, reject immediately
        long contentLength = request.getContentLengthLong();
        if (contentLength > MAX_BYTES) {
            rejectTooLarge(response);
            return;
        }

        // Wrap with a counting stream — enforces limit even for chunked encoding
        SizeLimitedRequestWrapper wrapped = new SizeLimitedRequestWrapper(request, MAX_BYTES);
        try {
            chain.doFilter(wrapped, response);
        } catch (RequestTooLargeException e) {
            if (!response.isCommitted()) {
                rejectTooLarge(response);
            }
        }
    }

    private void rejectTooLarge(HttpServletResponse response) throws IOException {
        log.warn("Rejected oversized request payload (exceeds {}MB)", MAX_BYTES / 1024 / 1024);
        response.setStatus(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE); // 413
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(
                JwtAuthFilter.jsonError("Request payload too large. Maximum allowed size is 1MB."));
    }

    // ── Inner classes ─────────────────────────────────────────────────────────

    static class RequestTooLargeException extends RuntimeException {
        RequestTooLargeException() { super("Request body exceeds size limit"); }
    }

    static class SizeLimitedRequestWrapper extends HttpServletRequestWrapper {
        private final long maxBytes;
        private SizeLimitedInputStream limitedStream;

        SizeLimitedRequestWrapper(HttpServletRequest request, long maxBytes) {
            super(request);
            this.maxBytes = maxBytes;
        }

        @Override
        public ServletInputStream getInputStream() throws IOException {
            if (limitedStream == null) {
                limitedStream = new SizeLimitedInputStream(super.getInputStream(), maxBytes);
            }
            return limitedStream;
        }
    }

    static class SizeLimitedInputStream extends ServletInputStream {
        private final InputStream delegate;
        private final long maxBytes;
        private long bytesRead = 0;

        SizeLimitedInputStream(InputStream delegate, long maxBytes) {
            this.delegate = delegate;
            this.maxBytes = maxBytes;
        }

        @Override
        public int read() throws IOException {
            int b = delegate.read();
            if (b != -1 && ++bytesRead > maxBytes) {
                throw new RequestTooLargeException();
            }
            return b;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            int n = delegate.read(b, off, len);
            if (n > 0) {
                bytesRead += n;
                if (bytesRead > maxBytes) throw new RequestTooLargeException();
            }
            return n;
        }

        @Override public boolean isFinished()  { try { return delegate.available() == 0; } catch (IOException e) { return true; } }
        @Override public boolean isReady()     { return true; }
        @Override public void setReadListener(ReadListener l) { }
    }
}
