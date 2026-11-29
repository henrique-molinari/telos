package app.telos.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Base64;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Perfil prod ponta a ponta: chave obrigatória, documentação desligada, cabeçalhos, limite de corpo e de requisições. */
@Tag("integration")
@ExtendWith(OutputCaptureExtension.class)
@ActiveProfiles("prod")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProdProfileIT {

    // Valores sintéticos de teste, sem uso fora dos testes.
    private static final String KEY = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    private static final String TOKEN = "tst" + java.util.UUID.randomUUID().toString().replace("-", "");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", TestInfra.POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", TestInfra.POSTGRES::getUsername);
        r.add("spring.datasource.password", TestInfra.POSTGRES::getPassword);
        r.add("telos.engine.base-url", TestInfra::engineBaseUrl);
        r.add("telos.assumptions.directory", () -> TestInfra.ASSUMPTIONS_DIR.toString());
        r.add("telos.security.data-encryption-key", () -> KEY);
        r.add("telos.security.api-token", () -> TOKEN);
        r.add("telos.security.write-per-minute", () -> "8");
        r.add("spring.flyway.placeholders.app_password", () -> TestInfra.APP_PASSWORD);
    }

    @Value("${local.server.port}")
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> send(HttpRequest.Builder b) throws Exception {
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder req(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    @Test
    void apiRequiresTheBearerTokenButHealthAndPagesStayPublic() throws Exception {
        assertThat(send(req("/api/v1/engine/version")).statusCode()).isEqualTo(401);
        assertThat(send(req("/api/v1/engine/version").header("Authorization", "Bearer errado")).statusCode()).isEqualTo(401);
        HttpResponse<String> ok = send(req("/api/v1/engine/version").header("Authorization", "Bearer " + TOKEN));
        assertThat(ok.statusCode()).isEqualTo(200);
        assertThat(ok.headers().firstValue("Cache-Control")).contains("no-store");
        assertThat(send(req("/api/v1/simulations/00000000-0000-0000-0000-000000000000")).statusCode()).isEqualTo(401);
        assertThat(send(req("/api/v1/health")).statusCode()).isEqualTo(200);
        assertThat(send(req("/api/v1/legal-notice")).statusCode()).isEqualTo(200);
        HttpResponse<String> page = send(req("/"));
        assertThat(page.statusCode()).isEqualTo(200);
        assertThat(page.headers().firstValue("Content-Security-Policy")).hasValueSatisfying(
                csp -> assertThat(csp).contains("default-src 'self'").contains("frame-ancestors 'none'"));
        assertThat(page.headers().firstValue("Permissions-Policy")).isPresent();
    }

    @Test
    void interactiveDocumentationIsOffInProduction() throws Exception {
        for (String path : new String[] {"/api/v1/docs", "/api/v1/openapi", "/swagger-ui/index.html", "/v3/api-docs"}) {
            int status = send(req(path).header("Authorization", "Bearer " + TOKEN)).statusCode();
            assertThat(status).as(path).isEqualTo(404);
        }
    }

    @Test
    void chunkedBodyAboveTheLimitIsRejectedEvenWithoutContentLength() throws Exception {
        byte[] big = ("{\"x\":\"" + "a".repeat(40_000) + "\"}").getBytes();
        HttpResponse<String> res = send(req("/api/v1/simulations").header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + TOKEN)
                .POST(HttpRequest.BodyPublishers.ofInputStream(() -> new ByteArrayInputStream(big))));
        assertThat(res.statusCode()).isEqualTo(413);
    }

    @Test
    void writesAboveTheRateLimitGet429() throws Exception {
        int last = 0;
        for (int i = 0; i < 12 && last != 429; i++) {
            last = send(req("/api/v1/simulations").header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + TOKEN).POST(HttpRequest.BodyPublishers.ofString("{}"))).statusCode();
        }
        assertThat(last).isEqualTo(429);
    }

    @Test
    void neitherTheAccessKeyNorTheUsersValuesReachTheLogs(CapturedOutput output) throws Exception {
        String marker = "7777.77"; // valor marcador sintético
        String body = "{\"taxEventDate\":\"2026-06-10\",\"uf\":\"RS\",\"municipalityCode\":4314902,\"ncm\":\"10063021\","
                + "\"cst\":\"000\",\"cClassTrib\":\"000001\",\"amount\":\"" + marker + "\",\"quantity\":\"1\",\"unit\":\"UN\"}";
        HttpResponse<String> ok = send(req("/api/v1/simulations").header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + TOKEN).POST(HttpRequest.BodyPublishers.ofString(body)));
        assertThat(ok.statusCode()).isEqualTo(201);
        send(req("/api/v1/simulations").header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + TOKEN + "x").POST(HttpRequest.BodyPublishers.ofString(body)));
        send(req("/api/v1/simulations").header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + TOKEN).POST(HttpRequest.BodyPublishers.ofString("{" + marker)));
        assertThat(output.getAll()).doesNotContain(marker).doesNotContain(TOKEN).doesNotContain("4314902");
    }
}
