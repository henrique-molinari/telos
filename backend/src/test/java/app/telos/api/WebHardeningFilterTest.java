package app.telos.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class WebHardeningFilterTest {

    private final WebHardeningFilter filter = new WebHardeningFilter();

    /** Requisição que declara exatamente o Content-Length informado (-1 = transferência em pedaços). */
    private static MockHttpServletRequest post(byte[] body, long declaredLength) {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/simulations") {
            @Override
            public long getContentLengthLong() {
                return declaredLength;
            }
        };
        req.setContent(body);
        return req;
    }

    @Test
    void chunkedBodyWithoutContentLengthAboveTheLimitIsRejected() throws Exception {
        MockHttpServletRequest req = post("a".repeat(WebHardeningFilter.MAX_BODY_BYTES + 1).getBytes(StandardCharsets.UTF_8), -1);
        assertThat(req.getContentLengthLong()).isEqualTo(-1);
        MockHttpServletResponse res = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        filter.doFilter(req, res, chain);
        assertThat(res.getStatus()).isEqualTo(413);
        assertThat(res.getContentAsString()).contains("CORPO_GRANDE_DEMAIS");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void declaredLengthAboveTheLimitIsRejectedWithoutReadingTheBody() throws Exception {
        MockHttpServletRequest req = post(new byte[0], WebHardeningFilter.MAX_BODY_BYTES + 1L);
        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(req, res, new MockFilterChain());
        assertThat(res.getStatus()).isEqualTo(413);
    }

    @Test
    void smallChunkedBodyReachesTheNextFilterIntact() throws Exception {
        byte[] body = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
        MockHttpServletRequest req = post(body, -1);
        MockHttpServletResponse res = new MockHttpServletResponse();
        AtomicReference<String> seen = new AtomicReference<>();
        filter.doFilter(req, res, (r, s) -> {
            try {
                seen.set(new String(r.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
        assertThat(res.getStatus()).isEqualTo(200);
        assertThat(seen.get()).isEqualTo("{\"ok\":true}");
    }

    @Test
    void apiResponsesAreNeverCachedAndSecurityHeadersAreSet() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/engine/version");
        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(req, res, new MockFilterChain());
        assertThat(res.getHeader("Cache-Control")).isEqualTo("no-store");
        assertThat(res.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(res.getHeader("Permissions-Policy")).contains("camera=()");
        assertThat(res.getHeader("Cross-Origin-Opener-Policy")).isEqualTo("same-origin");
        assertThat(res.getHeader("Content-Security-Policy")).contains("default-src 'self'", "object-src 'none'", "form-action 'self'");
    }

    @Test
    void staticPagesDoNotGetNoStoreButKeepTheCsp() throws Exception {
        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(new MockHttpServletRequest("GET", "/"), res, new MockFilterChain());
        assertThat(res.getHeader("Cache-Control")).isNull();
        assertThat(res.getHeader("Content-Security-Policy")).contains("frame-ancestors 'none'");
    }
}
