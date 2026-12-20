package app.telos.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import app.telos.simulation.FieldCipher;
import app.telos.simulation.SimulationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** A aplicação inteira contra PostgreSQL e motor reais: os quatro cenários da prova de ponta a ponta (P13) e mais. */
@Tag("integration")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SimulationApiIT {

    // Chave sintética de teste (32 bytes), sem uso fora dos testes.
    private static final String KEY = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", TestInfra.POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", TestInfra.POSTGRES::getUsername);
        r.add("spring.datasource.password", TestInfra.POSTGRES::getPassword);
        r.add("telos.engine.base-url", TestInfra::engineBaseUrl);
        r.add("telos.assumptions.directory", () -> TestInfra.ASSUMPTIONS_DIR.toString());
        r.add("telos.security.data-encryption-key", () -> KEY);
        r.add("spring.flyway.placeholders.app_password", () -> TestInfra.APP_PASSWORD);
    }

    @Value("${local.server.port}")
    int port;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    SimulationRepository repository;

    @Autowired
    FieldCipher cipher;

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final HttpClient http = HttpClient.newHttpClient();

    private record Reply(int status, JsonNode body, String raw) {
    }

    private Reply post(String json) throws Exception {
        return send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/simulations"))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build());
    }

    private Reply get(String path) throws Exception {
        return send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build());
    }

    private Reply send(HttpRequest req) throws Exception {
        HttpResponse<byte[]> res = http.send(req, HttpResponse.BodyHandlers.ofByteArray());
        String raw = new String(res.body(), StandardCharsets.UTF_8);
        boolean json = raw.startsWith("{") || raw.startsWith("[");
        return new Reply(res.statusCode(), json ? mapper.readTree(raw) : null, raw);
    }

    private static String body(String date, String extra) {
        return "{\"taxEventDate\":\"" + date + "\",\"uf\":\"RS\",\"municipalityCode\":4314902,\"ncm\":\"10063021\","
                + "\"cst\":\"000\",\"cClassTrib\":\"000001\",\"amount\":\"1000.00\",\"quantity\":\"1\",\"unit\":\"UN\"" + extra + "}";
    }

    @Test
    void scenarioA_2026_calculatedByEngineWithoutRates() throws Exception {
        Reply r = post(body("2026-06-10", ""));
        assertThat(r.status()).isEqualTo(201);
        JsonNode j = r.body();
        assertThat(j.get("itemState").asString()).isEqualTo("CALCULADO");
        assertThat(j.get("simulated").asBoolean()).isFalse();
        assertThat(j.at("/taxes/cbs/amount").asString()).isEqualTo("9.00");
        assertThat(j.at("/taxes/ibs/state/amount").asString()).isEqualTo("1.00");
        assertThat(j.at("/totals/cbs").asString()).isEqualTo("9.00");
        assertThat(j.at("/engine/version").asString()).isEqualTo("1.7.2");
        assertThat(j.at("/referenceDate/origin").asString()).isEqualTo("ENGINE_DATABASE");
        assertThat(j.at("/calculationMemory/cbs").asString()).contains("R$ 1.000,00");
        assertThat(j.get("legalNotice").asString()).contains("1.7.2").contains("Não é parecer");
        assertThat(j.get("assumptions")).hasSize(3);
    }

    @Test
    void scenarioB_2027_withRequestRates_isSimulation() throws Exception {
        Reply r = post(body("2027-03-10", ",\"nominalRates\":{\"cbs\":\"10.0\",\"ibsState\":\"5.0\",\"ibsMunicipal\":\"2.0\"}"));
        assertThat(r.status()).isEqualTo(201);
        JsonNode j = r.body();
        assertThat(j.get("simulated").asBoolean()).isTrue();
        assertThat(j.get("itemState").asString()).isEqualTo("CALCULO_SIMULADO");
        assertThat(j.at("/taxes/cbs/amount").asString()).isEqualTo("100.00");
        assertThat(j.at("/taxes/ibs/amount").asString()).isEqualTo("70.00");
        assertThat(j.at("/assumptions/0/status").asString()).isEqualTo("premissa");
        assertThat(j.at("/assumptions/0/origin").asString()).isEqualTo("REQUEST");
    }

    @Test
    void scenarioC_2027_withoutRatesAndWithoutPremise_isBlockedBeforeEngine() throws Exception {
        Reply r = post(body("2027-03-10", ""));
        assertThat(r.status()).isEqualTo(422);
        assertThat(r.body().get("code").asString()).isEqualTo("PREMISSA_AUSENTE");
        assertThat(r.body().get("year").asInt()).isEqualTo(2027);
    }

    @Test
    void scenarioD_emptyOrInvalidBody_isValidationError() throws Exception {
        Reply empty = post("{}");
        assertThat(empty.status()).isEqualTo(400);
        assertThat(empty.body().get("code").asString()).isEqualTo("ENTRADA_INVALIDA");
        assertThat(empty.body().get("errors")).isNotEmpty();
        Reply invalid = post("isto não é json");
        assertThat(invalid.status()).isEqualTo(400);
        Reply unknown = post(body("2026-06-10", ",\"campoNovo\":1"));
        assertThat(unknown.status()).isEqualTo(400);
    }

    @Test
    void yearInSyntheticTableUsesTablePremiseAndIsSimulation() throws Exception {
        Reply r = post(body("2030-05-05", ""));
        assertThat(r.status()).isEqualTo(201);
        assertThat(r.body().get("simulated").asBoolean()).isTrue();
        assertThat(r.body().at("/assumptions/0/origin").asString()).isEqualTo("TABLE");
        assertThat(r.body().at("/assumptions/0/source").asString()).contains("SINTÉTICO");
        assertThat(r.body().at("/taxes/cbs/amount").asString()).isEqualTo("15.00");
    }

    @Test
    void ratesInformedFor2026AreRejected() throws Exception {
        Reply r = post(body("2026-06-10", ",\"nominalRates\":{\"cbs\":\"1\",\"ibsState\":\"1\",\"ibsMunicipal\":\"1\"}"));
        assertThat(r.status()).isEqualTo(422);
        assertThat(r.body().get("code").asString()).isEqualTo("ALIQUOTAS_NAO_PERMITIDAS");
    }

    @Test
    void engineRejectionIsShownWithEngineErrors() throws Exception {
        Reply r = post("{\"taxEventDate\":\"2026-03-10\",\"uf\":\"RS\",\"municipalityCode\":4314902,\"ncm\":\"02013000\","
                + "\"cst\":\"200\",\"cClassTrib\":\"200035\",\"amount\":\"80.00\"}");
        assertThat(r.status()).isEqualTo(422);
        assertThat(r.body().get("code").asString()).isEqualTo("MOTOR_REJEITOU_ENTRADA");
        assertThat(r.body().at("/engineErrors/0/code").asString()).isEqualTo("REG-011");
    }

    @Test
    void historyIsEncryptedAtRestAndReadableById() throws Exception {
        Reply created = post(body("2026-06-10", ""));
        String id = created.body().get("id").asString();
        String stored = jdbc.sql("SELECT request_json || response_json || assumptions_json FROM simulation WHERE id = :id::uuid")
                .param("id", id).query(String.class).single();
        assertThat(stored).doesNotContain("1000.00").doesNotContain("4314902").doesNotContain("CALCULADO");
        Reply fetched = get("/api/v1/simulations/" + id);
        assertThat(fetched.status()).isEqualTo(200);
        assertThat(fetched.body().at("/taxes/cbs/amount").asString()).isEqualTo("9.00");
        assertThat(get("/api/v1/simulations/00000000-0000-0000-0000-000000000000").status()).isEqualTo(404);
        assertThat(get("/api/v1/simulations/nao-e-uuid").status()).isEqualTo(400);
    }

    @Test
    void metadataEndpoints() throws Exception {
        Reply health = get("/api/v1/health");
        assertThat(health.status()).isEqualTo(200);
        assertThat(health.body().get("status").asString()).isEqualTo("UP");
        assertThat(health.body().has("engine")).isFalse();
        assertThat(get("/api/v1/engine/version").body().get("version").asString()).isEqualTo("1.7.2");
        assertThat(get("/api/v1/assumptions?year=2026").body().get("origin").asString()).isEqualTo("ENGINE");
        assertThat(get("/api/v1/assumptions?year=2027").body().get("origin").asString()).isEqualTo("NONE");
        assertThat(get("/api/v1/assumptions?year=2030").body().get("origin").asString()).isEqualTo("TABLE");
        assertThat(get("/api/v1/assumptions?year=abc").status()).isEqualTo(400);
        assertThat(get("/api/v1/engine/classifications?date=2026-06-10").body()).isNotEmpty();
        assertThat(get("/api/v1/legal-notice").body().get("text").asString()).contains("1.7.2");
        assertThat(get("/api/v1/openapi").status()).isEqualTo(200);
        assertThat(get("/").raw()).contains("Telos");
    }

    @Test
    void corsIsClosedAndOversizedBodiesAreRejected() throws Exception {
        HttpRequest preflight = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/simulations"))
                .header("Origin", "http://outro-site.example").header("Access-Control-Request-Method", "POST")
                .method("OPTIONS", HttpRequest.BodyPublishers.noBody()).build();
        HttpResponse<String> res = http.send(preflight, HttpResponse.BodyHandlers.ofString());
        assertThat(res.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
        Reply big = post("{\"x\":\"" + "a".repeat(20_000) + "\"}");
        assertThat(big.status()).isEqualTo(413);
    }

    @Test
    void retentionRemovesOnlyOldHistory() throws Exception {
        String oldId = post(body("2026-06-10", "")).body().get("id").asString();
        String newId = post(body("2026-06-10", "")).body().get("id").asString();
        jdbc.sql("UPDATE simulation SET created_at = now() - interval '200 days' WHERE id = :id::uuid").param("id", oldId).update();
        int removed = repository.deleteOlderThan(java.time.Instant.now().minus(java.time.Duration.ofDays(90)));
        assertThat(removed).isGreaterThanOrEqualTo(1);
        assertThat(get("/api/v1/simulations/" + oldId).status()).isEqualTo(404);
        assertThat(get("/api/v1/simulations/" + newId).status()).isEqualTo(200);
    }

    @Test
    void legacyV1RowsAreRegravatedWithTheActiveKeyAndStayReadable() throws Exception {
        String id = post(body("2026-06-10", "")).body().get("id").asString();
        String json = cipher.decrypt(jdbc.sql("SELECT response_json FROM simulation WHERE id = :id::uuid")
                .param("id", id).query(String.class).single(), "simulation|response_json|" + id);
        // reproduz o formato v1 (sem id de chave e sem AAD) com a mesma chave
        byte[] iv = new byte[12];
        new java.security.SecureRandom().nextBytes(iv);
        javax.crypto.Cipher legacy = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");
        legacy.init(javax.crypto.Cipher.ENCRYPT_MODE, new javax.crypto.spec.SecretKeySpec(Base64.getDecoder().decode(KEY), "AES"),
                new javax.crypto.spec.GCMParameterSpec(128, iv));
        byte[] enc = legacy.doFinal(json.getBytes(StandardCharsets.UTF_8));
        byte[] all = new byte[iv.length + enc.length];
        System.arraycopy(iv, 0, all, 0, iv.length);
        System.arraycopy(enc, 0, all, iv.length, enc.length);
        jdbc.sql("UPDATE simulation SET response_json = :v WHERE id = :id::uuid")
                .param("v", "v1:" + Base64.getEncoder().encodeToString(all)).param("id", id).update();
        assertThat(get("/api/v1/simulations/" + id).status()).isEqualTo(200);

        assertThat(repository.reencryptAll()).isGreaterThanOrEqualTo(1);
        String stored = jdbc.sql("SELECT response_json FROM simulation WHERE id = :id::uuid").param("id", id)
                .query(String.class).single();
        assertThat(stored).startsWith("v2:k1:");
        assertThat(get("/api/v1/simulations/" + id).status()).isEqualTo(200);
    }

    @Test
    void blobSwappedBetweenRowsIsNotAccepted() throws Exception {
        String a = post(body("2026-06-10", "")).body().get("id").asString();
        String b = post(body("2026-06-10", "")).body().get("id").asString();
        String blobA = jdbc.sql("SELECT response_json FROM simulation WHERE id = :id::uuid").param("id", a)
                .query(String.class).single();
        jdbc.sql("UPDATE simulation SET response_json = :v WHERE id = :id::uuid").param("v", blobA).param("id", b).update();
        assertThat(get("/api/v1/simulations/" + b).status()).isEqualTo(500);
    }
}
