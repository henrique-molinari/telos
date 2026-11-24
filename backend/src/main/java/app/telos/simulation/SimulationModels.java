package app.telos.simulation;

import app.telos.assumptions.AssumptionModels.RequestRates;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Entrada e saída do caso de uso de simulação. Todo valor monetário ou alíquota de saída é string decimal. */
public final class SimulationModels {

    private SimulationModels() {
    }

    // ---- Entrada ----

    public record SelectiveTaxInput(String cst, String cClassTrib, BigDecimal amount, BigDecimal quantity, String unit) {
    }

    public record SimulationCommand(LocalDate taxEventDate, String uf, int municipalityCode, String ncm, String nbs,
                                    String cst, String cClassTrib, BigDecimal amount, BigDecimal quantity, String unit,
                                    SelectiveTaxInput selectiveTax, RequestRates rates) {
    }

    // ---- Saída ----

    public record SimulationResult(UUID id, Instant createdAt, int year, String itemState, boolean simulated,
                                   List<String> simulationReasons, Taxes taxes, Totals totals,
                                   List<ResultError> errors, List<UsedAssumption> assumptions, EngineInfo engine,
                                   ReferenceDate referenceDate, CalculationMemory calculationMemory,
                                   String legalNotice) {
    }

    public record Taxes(TaxLine cbs, IbsLine ibs, SelectiveLine is) {
    }

    /** rate = alíquota nominal usada; effectiveRate = após reduções do cClassTrib; amounts em R$. */
    public record TaxLine(String base, String rate, String reductionPercent, String effectiveRate, String amount) {
    }

    public record IbsLine(TaxLine state, TaxLine municipal, String amount) {
    }

    public record SelectiveLine(String base, String rate, String adRem, String amount) {
    }

    public record Totals(String baseCbsIbs, String cbs, String ibs, String is) {
    }

    public record ResultError(String code, String title, String pointer, String detail) {
    }

    /** valuePercent em percentual (8.8 = 8,8%). origin: ENGINE, REQUEST ou TABLE. */
    public record UsedAssumption(String tax, String valuePercent, String source, String sourceUrl, String sourceDate,
                                 String status, String origin) {
    }

    public record EngineInfo(String version, String databaseVersion, String databaseDescription) {
    }

    /** origin: ENGINE_DATABASE (data da base do motor) ou A_VERIFICAR. */
    public record ReferenceDate(String date, String origin) {
    }

    public record CalculationMemory(String cbs, String ibsState, String ibsMunicipal, String is) {
    }
}
