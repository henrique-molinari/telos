package app.telos.api;

import app.telos.assumptions.AssumptionCatalog;
import app.telos.assumptions.AssumptionModels.RateAssumption;
import app.telos.engine.EngineClient;
import app.telos.engine.EngineClient.CstEntry;
import app.telos.engine.EngineException;
import app.telos.engine.EngineModels.Version;
import app.telos.simulation.LegalNotice;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Saúde, versão do motor, premissas de alíquotas e listas para o formulário. */
@RestController
@RequestMapping("/api/v1")
@Validated
@Tag(name = "Metadados")
public class MetaController {

    private final DataSource dataSource;
    private final EngineClient engine;
    private final AssumptionCatalog catalog;
    private final LegalNotice legalNotice;

    public MetaController(DataSource dataSource, EngineClient engine, AssumptionCatalog catalog,
                          LegalNotice legalNotice) {
        this.legalNotice = legalNotice;
        this.dataSource = dataSource;
        this.engine = engine;
        this.catalog = catalog;
    }

    @GetMapping("/health")
    @Operation(summary = "Saúde do backend (banco) e informação sobre o motor")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        boolean dbUp = databaseUp();
        body.put("status", dbUp ? "UP" : "DOWN");
        body.put("database", dbUp ? "UP" : "DOWN");
        body.put("engine", engineUp() ? "UP" : "DOWN");
        return ResponseEntity.status(dbUp ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }

    @GetMapping("/legal-notice")
    @Operation(summary = "Aviso legal curto, preenchido com a versão e a data de referência do motor")
    public Map<String, String> legalNotice() {
        String version = "A VERIFICAR";
        LocalDate date = null;
        try {
            Version v = engine.version();
            version = v.versaoApp();
            date = v.dataVersaoDb() == null ? null : LocalDate.parse(v.dataVersaoDb());
        } catch (EngineException | java.time.format.DateTimeParseException e) {
            // sem motor, o aviso sai com "A VERIFICAR" nos campos variáveis
        }
        return Map.of("text", legalNotice.fill(version, date));
    }

    @GetMapping("/engine/version")
    @Operation(summary = "Versão do motor oficial e da base de dados dele")
    public Map<String, Object> engineVersion() {
        Version v = engine.version();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("version", v.versaoApp());
        body.put("databaseVersion", v.versaoDb());
        body.put("databaseDate", v.dataVersaoDb());
        body.put("databaseDescription", v.descricaoVersaoDb());
        body.put("environment", v.ambiente());
        return body;
    }

    @GetMapping("/engine/classifications")
    @Operation(summary = "CST e cClassTrib vigentes na data (lista do motor, para o formulário)")
    public List<CstEntry> classifications(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return engine.classifications(date);
    }

    @GetMapping("/assumptions")
    @Operation(summary = "Premissas de alíquotas de um ano (ou resumo dos anos cadastrados)")
    public Map<String, Object> assumptions(@RequestParam(required = false) @Min(2000) @Max(2200) Integer year) {
        Map<String, Object> body = new LinkedHashMap<>();
        int engineUntil = catalog.engineResolvedUntilYear();
        if (year == null) {
            body.put("engineResolvedUntilYear", engineUntil);
            body.put("tableYears", catalog.years());
            return body;
        }
        body.put("year", year);
        if (year <= engineUntil) {
            body.put("origin", "ENGINE");
            body.put("assumptions", List.of());
            body.put("message", "Em " + year + " o motor oficial resolve as alíquotas (referência do próprio motor); "
                    + "elas aparecem no resultado de cada simulação.");
            return body;
        }
        var table = catalog.forYear(year);
        if (table.isPresent()) {
            body.put("origin", "TABLE");
            body.put("assumptions", table.get().assumptions().stream().map(MetaController::view).toList());
        } else {
            body.put("origin", "NONE");
            body.put("assumptions", List.of());
            body.put("message", "Não há alíquotas cadastradas para " + year + ". A simulação exige que você informe as "
                    + "alíquotas (erro PREMISSA_AUSENTE caso contrário).");
        }
        return body;
    }

    private static Map<String, Object> view(RateAssumption a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("tax", a.tax().name());
        m.put("valuePercent", a.value().toPlainString());
        m.put("source", a.source());
        m.put("sourceUrl", a.sourceUrl());
        m.put("sourceDate", a.sourceDate().toString());
        m.put("status", a.status().name());
        return m;
    }

    private boolean databaseUp() {
        try (var c = dataSource.getConnection()) {
            return c.isValid(2);
        } catch (Exception e) {
            return false;
        }
    }

    private boolean engineUp() {
        try {
            engine.version();
            return true;
        } catch (EngineException e) {
            return false;
        }
    }
}
