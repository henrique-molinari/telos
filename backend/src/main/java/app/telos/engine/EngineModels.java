package app.telos.engine;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;
import java.util.List;

/**
 * DTOs do motor oficial (Regime Regular, tag 1.7.2), conforme o OpenAPI do motor em execução
 * (ver docs/API_MOTOR.md). Na entrada vão números JSON; na saída o motor devolve valores como string.
 */
public final class EngineModels {

    private EngineModels() {
    }

    // ---- Entrada (OperacaoInput) ----

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Operation(String id, String versao, String dhFatoGerador, Integer municipio, String uf, List<Item> itens) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(Integer numero, String ncm, String nbs, String cst, String cClassTrib, BigDecimal baseCalculo,
                       BigDecimal quantidade, String unidade, SelectiveTax impostoSeletivo,
                       NominalRates aliquotasNominais) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SelectiveTax(String cst, String cClassTrib, BigDecimal baseCalculo, BigDecimal quantidade,
                               String unidade) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record NominalRates(BigDecimal cbs, BigDecimal ibsEstadual, BigDecimal ibsMunicipal,
                               SelectiveRates impostoSeletivo) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SelectiveRates(BigDecimal adValorem, BigDecimal adRem) {
    }

    // ---- Saída (ObservabilidadeROCDomain) ----

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Observability(List<ItemResult> objetos, Totals total) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ItemResult(Integer nObj, String estadoItem, TribCalc tribCalc, List<EngineError> erros) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TribCalc(IsGroup IS, IbsCbsGroup IBSCBS) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IsGroup(String CSTIS, String cClassTribIS, String vBCIS, String pIS, String adRemIS, String uTrib,
                          String qTrib, String vIS, String memoriaCalculo) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IbsCbsGroup(String CST, String cClassTrib, GroupIbsCbs gIBSCBS, Memory memoriaCalculo) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GroupIbsCbs(String vBC, IbsPart gIBSUF, IbsMunPart gIBSMun, String vIBS, CbsPart gCBS) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IbsPart(String pIBSUF, Reduction gRed, String vIBSUF) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IbsMunPart(String pIBSMun, Reduction gRed, String vIBSMun) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CbsPart(String pCBS, Reduction gRed, String vCBS) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Reduction(String pRedAliq, String pAliqEfet) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Memory(String cbs, String ibsUF, String ibsMun) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EngineError(String type, String title, String code, String pointer, String detail) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Totals(TotalsTrib tribCalc) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TotalsTrib(IsTotal ISTot, IbsCbsTotal IBSCBSTot) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IsTotal(String vIS) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IbsCbsTotal(String vBCIBSCBS, IbsTotal gIBS, CbsTotal gCBS) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IbsTotal(IbsUfTotal gIBSUF, IbsMunTotal gIBSMun, String vIBS) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IbsUfTotal(String vIBSUF) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record IbsMunTotal(String vIBSMun) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CbsTotal(String vCBS) {
    }

    // ---- Metadados ----

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Version(String ambiente, String dataVersaoDb, String descricaoVersaoApp, String descricaoVersaoDb,
                          String versaoApp, String versaoDb) {
    }

    /** Resposta do cálculo mais os headers relevantes que o motor devolve. */
    public record Calculation(Observability body, Integer simulationWarningCode, String appVersionHeader,
                              String dbVersionHeader) {
    }
}
