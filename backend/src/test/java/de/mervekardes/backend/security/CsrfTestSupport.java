package de.mervekardes.backend.security;

import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.ArrayList;
import java.util.List;

/**
 * Sends a CSRF token the way the frontend does: the same value in the XSRF-TOKEN cookie and the
 * X-XSRF-TOKEN header. Used instead of Spring's {@code csrf()} test helper, which silently swaps
 * the cookie repository for a session-based one in the shared filter chain, so later tests would
 * no longer test our real CSRF setup.
 */
public final class CsrfTestSupport {

    private static final String TOKEN = "test-csrf-token";

    private CsrfTestSupport() {
    }

    public static RequestPostProcessor csrfCookieAndHeader() {
        return request -> {
            List<Cookie> cookies = new ArrayList<>();
            if (request.getCookies() != null) {
                cookies.addAll(List.of(request.getCookies()));
            }
            cookies.add(new Cookie("XSRF-TOKEN", TOKEN));
            request.setCookies(cookies.toArray(Cookie[]::new));
            request.addHeader("X-XSRF-TOKEN", TOKEN);
            return request;
        };
    }
}
