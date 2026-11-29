package app.telos.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class RateLimitFilterTest {

    /** Relógio controlável. */
    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-11-29T12:00:00Z");

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final MutableClock clock = new MutableClock();
    private final RateLimitFilter filter =
            new RateLimitFilter(new ApiSecurityProperties(null, false, 5, 2), clock);

    private int call(String method, String path, String ip) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest(method, path);
        req.setRemoteAddr(ip);
        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(req, res, new MockFilterChain());
        return res.getStatus();
    }

    @Test
    void writesAboveTheLimitGet429WithRetryAfter() throws Exception {
        assertThat(call("POST", "/api/v1/simulations", "10.0.0.1")).isEqualTo(200);
        assertThat(call("POST", "/api/v1/simulations", "10.0.0.1")).isEqualTo(200);
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/simulations");
        req.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(req, res, new MockFilterChain());
        assertThat(res.getStatus()).isEqualTo(429);
        assertThat(res.getHeader("Retry-After")).isEqualTo("60");
        assertThat(res.getContentAsString()).contains("LIMITE_EXCEDIDO");
    }

    @Test
    void limitIsPerAddressAndResetsAfterTheWindow() throws Exception {
        for (int i = 0; i < 2; i++) {
            call("POST", "/api/v1/simulations", "10.0.0.1");
        }
        assertThat(call("POST", "/api/v1/simulations", "10.0.0.1")).isEqualTo(429);
        assertThat(call("POST", "/api/v1/simulations", "10.0.0.2")).isEqualTo(200);
        clock.advance(Duration.ofSeconds(61));
        assertThat(call("POST", "/api/v1/simulations", "10.0.0.1")).isEqualTo(200);
    }

    @Test
    void readsHaveTheirOwnLimitAndHealthAndStaticPagesAreExempt() throws Exception {
        for (int i = 0; i < 5; i++) {
            assertThat(call("GET", "/api/v1/engine/version", "10.0.0.3")).isEqualTo(200);
        }
        assertThat(call("GET", "/api/v1/engine/version", "10.0.0.3")).isEqualTo(429);
        for (int i = 0; i < 50; i++) {
            assertThat(call("GET", "/api/v1/health", "10.0.0.3")).isEqualTo(200);
            assertThat(call("GET", "/app.js", "10.0.0.3")).isEqualTo(200);
        }
    }
}
