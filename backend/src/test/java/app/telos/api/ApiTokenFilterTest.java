package app.telos.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class ApiTokenFilterTest {

    // Valor sintético de teste, sem uso fora dos testes.
    private static final String TOKEN = "tst" + java.util.UUID.randomUUID().toString().replace("-", "");

    private static ApiTokenFilter filter(String token, boolean require) {
        return new ApiTokenFilter(new ApiSecurityProperties(token, require, 240, 30));
    }

    private static MockHttpServletResponse call(ApiTokenFilter f, String path, String authorization) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", path);
        if (authorization != null) {
            req.addHeader("Authorization", authorization);
        }
        MockHttpServletResponse res = new MockHttpServletResponse();
        f.doFilter(req, res, new MockFilterChain());
        return res;
    }

    @Test
    void protectedRoutesRejectMissingWrongAndMalformedCredentials() throws Exception {
        ApiTokenFilter f = filter(TOKEN, true);
        for (String bad : new String[] {null, "", "Bearer ", "Bearer errado", "Basic " + TOKEN, TOKEN, "Bearer " + TOKEN + "x"}) {
            MockHttpServletResponse res = call(f, "/api/v1/simulations/abc", bad);
            assertThat(res.getStatus()).as("credencial: %s", bad == null ? "ausente" : "inválida").isEqualTo(401);
            assertThat(res.getHeader("WWW-Authenticate")).isEqualTo("Bearer");
            assertThat(res.getContentAsString()).contains("NAO_AUTENTICADO").doesNotContain(TOKEN);
        }
    }

    @Test
    void correctTokenPassesAndSchemeIsCaseInsensitive() throws Exception {
        ApiTokenFilter f = filter(TOKEN, true);
        assertThat(call(f, "/api/v1/engine/version", "Bearer " + TOKEN).getStatus()).isEqualTo(200);
        assertThat(call(f, "/api/v1/engine/version", "bearer " + TOKEN).getStatus()).isEqualTo(200);
    }

    @Test
    void healthLegalNoticeAndStaticPagesStayPublic() throws Exception {
        ApiTokenFilter f = filter(TOKEN, true);
        assertThat(call(f, "/api/v1/health", null).getStatus()).isEqualTo(200);
        assertThat(call(f, "/api/v1/legal-notice", null).getStatus()).isEqualTo(200);
        assertThat(call(f, "/", null).getStatus()).isEqualTo(200);
        assertThat(call(f, "/app.js", null).getStatus()).isEqualTo(200);
    }

    @Test
    void requiredTokenMissingOrWeakStopsTheApplication() {
        assertThatThrownBy(() -> filter("", true)).isInstanceOf(IllegalStateException.class).hasMessageContaining("TELOS_API_TOKEN");
        assertThatThrownBy(() -> filter(null, true)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> filter("curta", false)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32");
    }

    @Test
    void withoutTokenAndNotRequiredTheApiIsOpenForLocalDevelopment() throws Exception {
        assertThat(call(filter("", false), "/api/v1/simulations/abc", null).getStatus()).isEqualTo(200);
    }
}
