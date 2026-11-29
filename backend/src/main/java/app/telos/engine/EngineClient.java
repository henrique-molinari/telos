package app.telos.engine;

import app.telos.engine.EngineException.Kind;
import app.telos.engine.EngineModels.Calculation;
import app.telos.engine.EngineModels.EngineError;
import app.telos.engine.EngineModels.Observability;
import app.telos.engine.EngineModels.Operation;
import app.telos.engine.EngineModels.Version;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Adaptador do motor oficial da Receita Federal (ADR-0002). Único ponto de contato com o motor: a Telos não
 * reimplementa fórmulas. Usa sempre o endpoint de observabilidade, que devolve o estado de cada item.
 */
@Component
public class EngineClient {

    private static final String CALC_PATH = "/observabilidade/regime-geral";
    private static final String VERSION_PATH = "/dados-abertos/versao";
    private static final String CST_PATH = "/dados-abertos/situacoes-tributarias/cbs-ibs";
    private static final String WARNING_HEADER = "x-warning-dados-simulados";
    /** Teto do corpo lido do motor: a resposta nunca é carregada inteira sem limite na memória. */
    static final int MAX_RESPONSE_BYTES = 5 * 1024 * 1024;

    private final RestClient client;
    private final JsonMapper mapper;
    private final EngineProperties props;
    private final AtomicReference<CachedVersion> versionCache = new AtomicReference<>();

    public EngineClient(RestClient engineRestClient, JsonMapper mapper, EngineProperties props) {
        this.client = engineRestClient;
        this.mapper = mapper;
        this.props = props;
    }

    /** Envia uma operação ao motor e devolve o corpo interpretado e os headers de interesse. */
    public Calculation calculate(Operation operation) {
        ResponseEntity<byte[]> response = exchange(() -> client.post()
                .uri(CALC_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(operation)
                .exchange(EngineClient::readCapped));

        int status = response.getStatusCode().value();
        if (status == 200) {
            Observability body = parse(response.getBody(), Observability.class);
            if (body == null || body.objetos() == null || body.objetos().isEmpty()) {
                throw new EngineException(Kind.INVALID_RESPONSE, "O motor devolveu uma resposta sem itens.", null);
            }
            Integer warning = parseWarning(response.getHeaders().getFirst(WARNING_HEADER));
            return new Calculation(body, warning, response.getHeaders().getFirst("X-CALC-APP-VERSION"),
                    response.getHeaders().getFirst("X-CALC-DB-VERSION"));
        }
        throw mapError(status, response.getBody());
    }

    /** Versão do motor e da base de dados; a data da base é a data de referência dos resultados. */
    public Version version() {
        CachedVersion cached = versionCache.get();
        if (cached != null && Instant.now().isBefore(cached.expiresAt())) {
            return cached.version();
        }
        ResponseEntity<byte[]> response = exchange(() -> client.get()
                .uri(VERSION_PATH)
                .accept(MediaType.APPLICATION_JSON)
                .exchange(EngineClient::readCapped));
        if (response.getStatusCode().value() != 200) {
            throw mapError(response.getStatusCode().value(), response.getBody());
        }
        Version version = parse(response.getBody(), Version.class);
        if (version == null || version.versaoApp() == null) {
            throw new EngineException(Kind.INVALID_RESPONSE, "O motor devolveu uma versão em formato inesperado.", null);
        }
        versionCache.set(new CachedVersion(version, Instant.now().plus(props.metadataCacheTtl())));
        return version;
    }

    /** Lista de CST e suas classificações (cClassTrib) vigentes na data, para o formulário. */
    public List<CstEntry> classifications(LocalDate date) {
        ResponseEntity<byte[]> response = exchange(() -> client.get()
                .uri(uri -> uri.path(CST_PATH).queryParam("data", date.toString()).build())
                .accept(MediaType.APPLICATION_JSON)
                .exchange(EngineClient::readCapped));
        if (response.getStatusCode().value() != 200) {
            throw mapError(response.getStatusCode().value(), response.getBody());
        }
        byte[] body = response.getBody();
        try {
            return mapper.readValue(new String(body, StandardCharsets.UTF_8),
                    new tools.jackson.core.type.TypeReference<List<CstEntry>>() { });
        } catch (JacksonException e) {
            throw new EngineException(Kind.INVALID_RESPONSE, "Lista de classificações em formato inesperado.", e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CstEntry(String codigo, String descricao, List<ClassEntry> classificacoesTributarias) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ClassEntry(String codigo, String descricao) {
    }

    private record CachedVersion(Version version, Instant expiresAt) {
    }

    // ---- internos ----

    private static ResponseEntity<byte[]> readCapped(org.springframework.http.HttpRequest request,
            RestClient.RequestHeadersSpec.ConvertibleClientHttpResponse response) throws java.io.IOException {
        byte[] body = response.getBody().readNBytes(MAX_RESPONSE_BYTES + 1);
        if (body.length > MAX_RESPONSE_BYTES) {
            throw new EngineException(Kind.INVALID_RESPONSE, "A resposta do motor excede o limite de tamanho.", null);
        }
        return ResponseEntity.status(response.getStatusCode()).headers(response.getHeaders()).body(body);
    }

    private ResponseEntity<byte[]> exchange(java.util.function.Supplier<ResponseEntity<byte[]>> call) {
        try {
            return call.get();
        } catch (ResourceAccessException e) {
            if (isTimeout(e)) {
                throw new EngineException(Kind.TIMEOUT, "O motor não respondeu dentro do tempo limite.", e);
            }
            throw new EngineException(Kind.UNAVAILABLE, "O motor está inacessível.", e);
        } catch (org.springframework.web.client.RestClientException e) {
            throw new EngineException(Kind.UNAVAILABLE, "Falha ao chamar o motor.", e);
        }
    }

    private static boolean isTimeout(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof HttpTimeoutException || t instanceof java.net.SocketTimeoutException) {
                return true;
            }
            if (t == t.getCause()) {
                break;
            }
        }
        return false;
    }

    private <T> T parse(byte[] body, Class<T> type) {
        if (body == null || body.length == 0) {
            return null;
        }
        try {
            return mapper.readValue(new String(body, StandardCharsets.UTF_8), type);
        } catch (JacksonException e) {
            throw new EngineException(Kind.INVALID_RESPONSE, "O motor devolveu uma resposta em formato inesperado.", e);
        }
    }

    private static Integer parseWarning(String header) {
        if (header == null || header.isBlank()) {
            return null;
        }
        try {
            return Integer.valueOf(header.trim());
        } catch (NumberFormatException e) {
            return -1; // header presente, porém com valor fora do documentado: ainda indica simulação
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ProblemBody(String detail, String title, List<EngineError> errors) {
    }

    private EngineException mapError(int status, byte[] body) {
        List<EngineError> errors = List.of();
        String detail = null;
        try {
            ProblemBody problem = parse(body, ProblemBody.class);
            if (problem != null) {
                detail = problem.detail();
                if (problem.errors() != null) {
                    errors = problem.errors();
                }
            }
        } catch (EngineException ignored) {
            // corpo não é problem+json; segue com a mensagem genérica
        }
        if (status == 400 || status == 422) {
            return new EngineException(Kind.REJECTED, detail != null ? detail : "O motor recusou a entrada.", errors, null);
        }
        return new EngineException(Kind.FAILURE, "O motor respondeu com erro HTTP " + status + ".", errors, null);
    }
}
