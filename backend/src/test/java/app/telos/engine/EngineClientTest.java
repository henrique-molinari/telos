package app.telos.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.telos.engine.EngineException.Kind;
import app.telos.engine.EngineModels.Calculation;
import app.telos.engine.EngineModels.Item;
import app.telos.engine.EngineModels.Operation;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/** Tratamento de respostas e erros do adaptador, contra um servidor HTTP local que imita o motor (sem Docker). */
class EngineClientTest {

    private HttpServer server;
    private final AtomicReference<Consumer<HttpExchange>> handler = new AtomicReference<>();
    private final AtomicInteger versionHits = new AtomicInteger();
    private EngineClient client;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/calculadora/dados-abertos/versao", ex -> {
            versionHits.incrementAndGet();
            reply(ex, 200, "{\"versaoApp\":\"1.7.2\",\"versaoDb\":\"V0073\",\"dataVersaoDb\":\"2026-11-09\",\"campoNovo\":1}", null);
        });
        server.createContext("/api/calculadora/observabilidade/regime-geral", ex -> handler.get().accept(ex));
        server.start();
        client = newClient(server.getAddress().getPort(), Duration.ofMillis(400));
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private static EngineClient newClient(int port, Duration readTimeout) {
        var factory = new JdkClientHttpRequestFactory(java.net.http.HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(500)).build());
        factory.setReadTimeout(readTimeout);
        RestClient rc = RestClient.builder().baseUrl("http://127.0.0.1:" + port + "/api/calculadora").requestFactory(factory).build();
        return new EngineClient(rc, JsonMapper.builder().build(),
                new EngineProperties("x", Duration.ofMillis(500), readTimeout, Duration.ofMinutes(1)));
    }

    private static void reply(HttpExchange ex, int status, String body, String warning) {
        try (ex) {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", status >= 400 ? "application/problem+json" : "application/json");
            ex.getResponseHeaders().add("X-CALC-APP-VERSION", "1.7.2");
            if (warning != null) {
                ex.getResponseHeaders().add("x-warning-dados-simulados", warning);
            }
            ex.sendResponseHeaders(status, bytes.length);
            ex.getResponseBody().write(bytes);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Operation op() {
        return new Operation("id1", "1.0.0", "2026-06-10T12:00:00-03:00", 4314902, "RS",
                List.of(new Item(1, "10063021", null, "000", "000001", new BigDecimal("1000.00"), null, null, null, null)));
    }

    private static final String OK_BODY = "{\"objetos\":[{\"nObj\":1,\"estadoItem\":\"CALCULADO\",\"tribCalc\":{\"IBSCBS\":"
            + "{\"CST\":\"000\",\"memoriaCalculo\":{\"cbs\":\"Operação de consumo, base de R$ 1.000,00\"}}}}],\"x\":1}";

    @Test
    void parsesSuccessWithUtf8WarningAndHeaders() {
        handler.set(ex -> reply(ex, 200, OK_BODY, "6"));
        Calculation c = client.calculate(op());
        assertThat(c.simulationWarningCode()).isEqualTo(6);
        assertThat(c.appVersionHeader()).isEqualTo("1.7.2");
        assertThat(c.body().objetos().get(0).estadoItem()).isEqualTo("CALCULADO");
        assertThat(c.body().objetos().get(0).tribCalc().IBSCBS().memoriaCalculo().cbs()).contains("Operação").contains("R$ 1.000,00");
    }

    @Test
    void warningHeaderAbsentOrUnexpected() {
        handler.set(ex -> reply(ex, 200, OK_BODY, null));
        assertThat(client.calculate(op()).simulationWarningCode()).isNull();
        handler.set(ex -> reply(ex, 200, OK_BODY, "abc"));
        assertThat(client.calculate(op()).simulationWarningCode()).isEqualTo(-1);
    }

    @Test
    void sendsDecimalsAsPlainJsonNumbersAndNoNulls() {
        AtomicReference<String> sent = new AtomicReference<>();
        handler.set(ex -> {
            try {
                sent.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
            reply(ex, 200, OK_BODY, null);
        });
        client.calculate(op());
        assertThat(sent.get()).contains("\"baseCalculo\":1000.00").doesNotContain("null").doesNotContain("E+");
    }

    @Test
    void validationErrorsBecomeRejected() {
        handler.set(ex -> reply(ex, 422, "{\"detail\":\"O cálculo contém 1 erro(s).\",\"errors\":[{\"code\":\"VAL-001\","
                + "\"title\":\"Campo obrigatório não informado\",\"pointer\":\"#/versao\",\"detail\":\"x\"}]}", null));
        assertThatThrownBy(() -> client.calculate(op())).isInstanceOfSatisfying(EngineException.class, e -> {
            assertThat(e.kind()).isEqualTo(Kind.REJECTED);
            assertThat(e.engineErrors()).extracting(EngineModels.EngineError::code).containsExactly("VAL-001");
        });
    }

    @Test
    void responseAboveTheSizeCapIsRejectedInsteadOfLoadedWhole() {
        String huge = "{\"detail\":\"" + "x".repeat(EngineClient.MAX_RESPONSE_BYTES + 10) + "\"}";
        handler.set(ex -> reply(ex, 200, huge, null));
        assertThatThrownBy(() -> client.calculate(op())).isInstanceOfSatisfying(EngineException.class,
                e -> assertThat(e.kind()).isEqualTo(Kind.INVALID_RESPONSE));
    }

    @Test
    void serverErrorBecomesFailure() {
        handler.set(ex -> reply(ex, 500, "erro interno em texto puro", null));
        assertThatThrownBy(() -> client.calculate(op())).isInstanceOfSatisfying(EngineException.class,
                e -> assertThat(e.kind()).isEqualTo(Kind.FAILURE));
    }

    @Test
    void malformedOrEmptyBodyBecomesInvalidResponse() {
        handler.set(ex -> reply(ex, 200, "isto não é json", null));
        assertThatThrownBy(() -> client.calculate(op())).isInstanceOfSatisfying(EngineException.class,
                e -> assertThat(e.kind()).isEqualTo(Kind.INVALID_RESPONSE));
        handler.set(ex -> reply(ex, 200, "{\"objetos\":[]}", null));
        assertThatThrownBy(() -> client.calculate(op())).isInstanceOfSatisfying(EngineException.class,
                e -> assertThat(e.kind()).isEqualTo(Kind.INVALID_RESPONSE));
    }

    @Test
    void slowEngineBecomesTimeout() {
        handler.set(ex -> {
            try {
                Thread.sleep(1500);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            reply(ex, 200, OK_BODY, null);
        });
        assertThatThrownBy(() -> client.calculate(op())).isInstanceOfSatisfying(EngineException.class,
                e -> assertThat(e.kind()).isEqualTo(Kind.TIMEOUT));
    }

    @Test
    void unreachableEngineBecomesUnavailable() throws IOException {
        int port = server.getAddress().getPort();
        server.stop(0);
        EngineClient dead = newClient(port, Duration.ofMillis(400));
        assertThatThrownBy(() -> dead.calculate(op())).isInstanceOfSatisfying(EngineException.class,
                e -> assertThat(e.kind()).isEqualTo(Kind.UNAVAILABLE));
    }

    @Test
    void versionIsParsedIgnoringUnknownFieldsAndCached() {
        assertThat(client.version().dataVersaoDb()).isEqualTo("2026-11-09");
        client.version();
        client.version();
        assertThat(versionHits.get()).isEqualTo(1);
    }
}
