package app.telos.api;

import app.telos.assumptions.AssumptionException;
import app.telos.engine.EngineException;
import app.telos.simulation.SimulationException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Todos os erros da API saem como Problem Details (RFC 9457) com a propriedade "code".
 * Nunca ecoa o conteúdo da operação do usuário em mensagens ou logs.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    static ProblemDetail problem(HttpStatus status, String code, String title, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(title);
        pd.setType(URI.create("urn:telos:problem:" + code.toLowerCase().replace('_', '-')));
        pd.setProperty("code", code);
        return pd;
    }

    // ---- validação de entrada ----

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> fields = new ArrayList<>();
        ex.getBindingResult().getFieldErrors().forEach(fe -> fields.add(fieldError(fe)));
        ex.getBindingResult().getGlobalErrors().forEach(ge -> fields.add(Map.of(
                "field", ge.getObjectName(), "message", String.valueOf(ge.getDefaultMessage()))));
        return validation(fields);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
                                                                            HttpHeaders headers, HttpStatusCode status,
                                                                            WebRequest request) {
        List<Map<String, String>> fields = new ArrayList<>();
        ex.getParameterValidationResults().forEach(r -> r.getResolvableErrors().forEach(e -> fields.add(Map.of(
                "field", r.getMethodParameter().getParameterName() == null ? "parameter" : r.getMethodParameter().getParameterName(),
                "message", String.valueOf(e.getDefaultMessage())))));
        return validation(fields);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "ENTRADA_INVALIDA", "Entrada inválida",
                "O corpo da requisição está ausente ou não é um JSON válido para esta operação.");
        return ResponseEntity.badRequest().body(pd);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ProblemDetail> typeMismatch(MethodArgumentTypeMismatchException ex) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "ENTRADA_INVALIDA", "Entrada inválida",
                "O parâmetro '" + ex.getName() + "' tem formato inválido.");
        return ResponseEntity.badRequest().body(pd);
    }

    private static Map<String, String> fieldError(FieldError fe) {
        return Map.of("field", fe.getField(), "message", String.valueOf(fe.getDefaultMessage()));
    }

    private static ResponseEntity<Object> validation(List<Map<String, String>> fields) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "ENTRADA_INVALIDA", "Entrada inválida",
                "Há campos inválidos ou ausentes. Corrija e envie novamente.");
        pd.setProperty("errors", fields);
        return ResponseEntity.badRequest().body(pd);
    }

    // ---- regras da Telos ----

    @ExceptionHandler(AssumptionException.class)
    ResponseEntity<ProblemDetail> assumption(AssumptionException ex) {
        ProblemDetail pd = problem(HttpStatus.UNPROCESSABLE_ENTITY, ex.code(), titleFor(ex.code()), ex.getMessage());
        if (ex instanceof AssumptionException.Missing m) {
            pd.setProperty("year", m.year());
        }
        return ResponseEntity.unprocessableEntity().body(pd);
    }

    private static String titleFor(String code) {
        return switch (code) {
            case "PREMISSA_AUSENTE" -> "Alíquotas não cadastradas para o ano";
            case "ALIQUOTAS_NAO_PERMITIDAS" -> "Alíquotas informadas não são aceitas neste ano";
            case "ALIQUOTAS_INCOMPLETAS" -> "Alíquotas incompletas";
            default -> "Erro nas alíquotas";
        };
    }

    @ExceptionHandler(SimulationException.class)
    ResponseEntity<ProblemDetail> simulation(SimulationException ex) {
        ProblemDetail pd = problem(HttpStatus.UNPROCESSABLE_ENTITY, ex.code(), "Simulação não concluída", ex.getMessage());
        pd.setProperty("errors", ex.errors());
        return ResponseEntity.unprocessableEntity().body(pd);
    }

    // ---- motor ----

    @ExceptionHandler(EngineException.class)
    ResponseEntity<ProblemDetail> engine(EngineException ex) {
        HttpStatus status;
        String code;
        String title;
        String detail;
        switch (ex.kind()) {
            case REJECTED -> {
                status = HttpStatus.UNPROCESSABLE_ENTITY;
                code = "MOTOR_REJEITOU_ENTRADA";
                title = "O motor oficial recusou a entrada";
                detail = "O motor oficial da Receita encontrou problemas nos dados informados. Veja 'engineErrors'.";
            }
            case TIMEOUT -> {
                status = HttpStatus.GATEWAY_TIMEOUT;
                code = "MOTOR_TEMPO_ESGOTADO";
                title = "O motor oficial demorou demais";
                detail = "O motor oficial não respondeu no tempo limite. Tente novamente em instantes.";
            }
            case UNAVAILABLE -> {
                status = HttpStatus.SERVICE_UNAVAILABLE;
                code = "MOTOR_INDISPONIVEL";
                title = "O motor oficial está indisponível";
                detail = "Não foi possível falar com o motor oficial. Nenhum valor foi estimado.";
            }
            case FAILURE -> {
                status = HttpStatus.BAD_GATEWAY;
                code = "MOTOR_FALHA";
                title = "Falha no motor oficial";
                detail = "O motor oficial falhou ao calcular. Nenhum valor foi estimado.";
            }
            default -> {
                status = HttpStatus.BAD_GATEWAY;
                code = "MOTOR_RESPOSTA_INVALIDA";
                title = "Resposta inesperada do motor oficial";
                detail = "O motor oficial devolveu uma resposta fora do formato esperado. Nenhum valor foi estimado.";
            }
        }
        log.warn("Erro do motor: {} ({})", code, ex.getCause() == null ? "sem causa" : ex.getCause().getClass().getSimpleName());
        ProblemDetail pd = problem(status, code, title, detail);
        if (!ex.engineErrors().isEmpty()) {
            // sem o campo "type" do motor, que traz a URL interna dele
            pd.setProperty("engineErrors", ex.engineErrors().stream()
                    .map(e -> new app.telos.simulation.SimulationModels.ResultError(e.code(), e.title(), e.pointer(), e.detail()))
                    .toList());
        }
        return ResponseEntity.status(status).body(pd);
    }

    // ---- genérico ----

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception ex) {
        StackTraceElement top = ex.getStackTrace().length > 0 ? ex.getStackTrace()[0] : null;
        log.error("Erro inesperado: {} em {}", ex.getClass().getName(), top);
        ProblemDetail pd = problem(HttpStatus.INTERNAL_SERVER_ERROR, "ERRO_INTERNO", "Erro interno",
                "Ocorreu um erro inesperado. Nenhum valor foi estimado.");
        return ResponseEntity.internalServerError().body(pd);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {
        if (body instanceof ProblemDetail pd && (pd.getProperties() == null || !pd.getProperties().containsKey("code"))) {
            pd.setProperty("code", "HTTP_" + statusCode.value());
        }
        return super.handleExceptionInternal(ex, body, headers, statusCode, request);
    }
}
