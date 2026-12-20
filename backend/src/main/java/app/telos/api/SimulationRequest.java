package app.telos.api;

import app.telos.assumptions.AssumptionModels.RequestRates;
import app.telos.simulation.SimulationModels.SelectiveTaxInput;
import app.telos.simulation.SimulationModels.SimulationCommand;
import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Corpo de POST /api/v1/simulations. Valores monetários e alíquotas como string decimal (ex.: "1000.00"). */
@Schema(description = "Simulação de CBS, IBS e IS de um item")
public record SimulationRequest(
        @Schema(description = "Data do fato gerador (AAAA-MM-DD)", example = "2026-06-10")
        @NotNull LocalDate taxEventDate,
        @Schema(example = "RS") @NotBlank @Pattern(regexp = "[A-Z]{2}", message = "deve ter a sigla da UF com 2 letras maiúsculas") String uf,
        @Schema(description = "Código IBGE do município", example = "4314902")
        @NotNull @Min(1) @Max(9999999) Integer municipalityCode,
        @Schema(description = "NCM (8 dígitos), para mercadorias. Informe NCM ou NBS.", example = "10063021")
        @Pattern(regexp = "\\d{8}", message = "deve ter 8 dígitos") String ncm,
        @Schema(description = "NBS (9 dígitos), para serviços. Informe NCM ou NBS.", example = "122011200")
        @Pattern(regexp = "\\d{9}", message = "deve ter 9 dígitos") String nbs,
        @Schema(example = "000") @NotBlank @Pattern(regexp = "\\d{3}", message = "deve ter 3 dígitos") String cst,
        @Schema(example = "000001") @NotBlank @Pattern(regexp = "\\d{6}", message = "deve ter 6 dígitos") String cClassTrib,
        @Schema(description = "Base de cálculo em R$ (string decimal)", example = "1000.00")
        @DecimalMin("0") @Digits(integer = 15, fraction = 4, message = "limite de 15 inteiros e 4 decimais") BigDecimal amount,
        @Schema(example = "1") @DecimalMin("0") @Digits(integer = 15, fraction = 4, message = "limite de 15 inteiros e 4 decimais") BigDecimal quantity,
        @Schema(description = "Unidade de medida, quando o item exige", example = "UN")
        @Size(max = 10) @Pattern(regexp = "[A-Za-z0-9]*", message = "use apenas letras e números") String unit,
        @Valid SelectiveTaxRequest selectiveTax,
        @Schema(description = "Alíquotas próprias, em %. Obrigatórias de 2027 em diante se não houver premissa cadastrada; proibidas em 2026.")
        @Valid NominalRatesRequest nominalRates) {

    public record SelectiveTaxRequest(
            @NotBlank @Pattern(regexp = "\\d{3}", message = "deve ter 3 dígitos") String cst,
            @NotBlank @Pattern(regexp = "\\d{6}", message = "deve ter 6 dígitos") String cClassTrib,
            @NotNull @DecimalMin("0") @Digits(integer = 15, fraction = 4, message = "limite de 15 inteiros e 4 decimais") BigDecimal amount,
            @NotNull @DecimalMin("0") @Digits(integer = 15, fraction = 4, message = "limite de 15 inteiros e 4 decimais") BigDecimal quantity,
            @NotBlank @Size(max = 10) @Pattern(regexp = "[A-Za-z0-9]*", message = "use apenas letras e números") String unit) {
    }

    public record NominalRatesRequest(
            @Schema(description = "% da CBS", example = "8.8") @RateRange BigDecimal cbs,
            @Schema(description = "% do IBS estadual") @RateRange BigDecimal ibsState,
            @Schema(description = "% do IBS municipal") @RateRange BigDecimal ibsMunicipal,
            @Valid SelectiveRatesRequest is) {
    }

    public record SelectiveRatesRequest(@RateRange BigDecimal adValorem, @RateRange BigDecimal adRem) {
    }

    @JsonIgnore
    @AssertTrue(message = "informe NCM ou NBS (exatamente um dos dois)")
    public boolean isNcmOrNbs() {
        boolean hasNcm = ncm != null && !ncm.isBlank();
        boolean hasNbs = nbs != null && !nbs.isBlank();
        return hasNcm != hasNbs;
    }

    @JsonIgnore
    @AssertTrue(message = "informe a base de cálculo (amount), salvo quando houver Imposto Seletivo")
    public boolean isAmountPresent() {
        return amount != null || selectiveTax != null;
    }

    public SimulationCommand toCommand() {
        SelectiveTaxInput is = selectiveTax == null ? null : new SelectiveTaxInput(selectiveTax.cst(),
                selectiveTax.cClassTrib(), selectiveTax.amount(), selectiveTax.quantity(), selectiveTax.unit());
        RequestRates rates = nominalRates == null ? null : new RequestRates(nominalRates.cbs(), nominalRates.ibsState(),
                nominalRates.ibsMunicipal(), nominalRates.is() == null ? null : nominalRates.is().adValorem(),
                nominalRates.is() == null ? null : nominalRates.is().adRem());
        return new SimulationCommand(taxEventDate, uf, municipalityCode, ncm, nbs, cst, cClassTrib, amount, quantity,
                unit, is, rates);
    }
}
