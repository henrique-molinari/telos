package app.telos.engine;

import app.telos.engine.EngineModels.EngineError;
import java.util.List;

/** Falha ao falar com o motor oficial. O adaptador nunca preenche números por conta própria (ADR-0002). */
public class EngineException extends RuntimeException {

    public enum Kind {
        /** Motor inalcançável (conexão recusada, DNS, rede). */
        UNAVAILABLE,
        /** Motor não respondeu dentro do tempo limite. */
        TIMEOUT,
        /** Motor recusou a entrada (HTTP 400/422 com erros de validação). */
        REJECTED,
        /** Motor respondeu com erro interno (HTTP 5xx). */
        FAILURE,
        /** Resposta do motor fora do formato esperado. */
        INVALID_RESPONSE
    }

    private final Kind kind;
    private final List<EngineError> engineErrors;

    public EngineException(Kind kind, String message, List<EngineError> engineErrors, Throwable cause) {
        super(message, cause);
        this.kind = kind;
        this.engineErrors = engineErrors == null ? List.of() : List.copyOf(engineErrors);
    }

    public EngineException(Kind kind, String message, Throwable cause) {
        this(kind, message, List.of(), cause);
    }

    public Kind kind() {
        return kind;
    }

    public List<EngineError> engineErrors() {
        return engineErrors;
    }
}
