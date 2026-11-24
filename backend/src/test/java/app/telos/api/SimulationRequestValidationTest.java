package app.telos.api;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Validação de entrada da API (dados sintéticos). */
class SimulationRequestValidationTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final JsonMapper mapper = JsonMapper.builder()
            .enable(tools.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();

    private Set<String> violations(String json) {
        SimulationRequest req = mapper.readValue(json, SimulationRequest.class);
        return validator.validate(req).stream().map(v -> v.getPropertyPath() + ": " + v.getMessage()).collect(Collectors.toSet());
    }

    private static final String VALID = "{\"taxEventDate\":\"2026-06-10\",\"uf\":\"RS\",\"municipalityCode\":4314902,"
            + "\"ncm\":\"10063021\",\"cst\":\"000\",\"cClassTrib\":\"000001\",\"amount\":\"1000.00\",\"quantity\":\"1\",\"unit\":\"UN\"}";

    @Test
    void validRequestHasNoViolations() {
        assertThat(violations(VALID)).isEmpty();
    }

    @Test
    void emptyObjectReportsAllRequiredFields() {
        assertThat(violations("{}")).anyMatch(s -> s.startsWith("taxEventDate")).anyMatch(s -> s.startsWith("uf"))
                .anyMatch(s -> s.startsWith("municipalityCode")).anyMatch(s -> s.startsWith("cst"))
                .anyMatch(s -> s.startsWith("cClassTrib")).anyMatch(s -> s.startsWith("ncmOrNbs"));
    }

    @Test
    void ncmAndNbsAreMutuallyExclusive() {
        assertThat(violations(VALID.replace("\"ncm\"", "\"nbs\":\"122011200\",\"ncm\"")))
                .anyMatch(s -> s.startsWith("ncmOrNbs"));
    }

    @Test
    void formatsAreChecked() {
        assertThat(violations(VALID.replace("\"RS\"", "\"rs\""))).anyMatch(s -> s.startsWith("uf"));
        assertThat(violations(VALID.replace("10063021", "123"))).anyMatch(s -> s.startsWith("ncm"));
        assertThat(violations(VALID.replace("\"000\"", "\"00A\""))).anyMatch(s -> s.startsWith("cst"));
        assertThat(violations(VALID.replace("\"000001\"", "\"1\""))).anyMatch(s -> s.startsWith("cClassTrib"));
        assertThat(violations(VALID.replace("4314902", "99999999"))).anyMatch(s -> s.startsWith("municipalityCode"));
        assertThat(violations(VALID.replace("\"UN\"", "\"UN;DROP\""))).anyMatch(s -> s.startsWith("unit"));
    }

    @Test
    void amountsMustBeNonNegativeAndBounded() {
        assertThat(violations(VALID.replace("1000.00", "-1"))).anyMatch(s -> s.startsWith("amount"));
        assertThat(violations(VALID.replace("1000.00", "1234567890123456"))).anyMatch(s -> s.startsWith("amount"));
        assertThat(violations(VALID.replace("1000.00", "1.00001"))).anyMatch(s -> s.startsWith("amount"));
    }

    @Test
    void amountIsOptionalOnlyWithSelectiveTax() {
        String noAmount = VALID.replace("\"amount\":\"1000.00\",", "");
        assertThat(violations(noAmount)).anyMatch(s -> s.startsWith("amountPresent"));
        String withIs = noAmount.replace("}", ",\"selectiveTax\":{\"cst\":\"000\",\"cClassTrib\":\"000001\",\"amount\":\"150.00\","
                + "\"quantity\":\"12\",\"unit\":\"LT\"}}");
        assertThat(violations(withIs)).isEmpty();
    }

    @Test
    void nominalRatesAreBoundedPercentages() {
        String ok = VALID.replace("}", ",\"nominalRates\":{\"cbs\":\"8.8\",\"ibsState\":\"0.05\",\"ibsMunicipal\":\"0\"}}");
        assertThat(violations(ok)).isEmpty();
        assertThat(violations(ok.replace("\"8.8\"", "\"100.1\""))).anyMatch(s -> s.contains("cbs"));
        assertThat(violations(ok.replace("\"8.8\"", "\"-1\""))).anyMatch(s -> s.contains("cbs"));
        assertThat(violations(ok.replace("\"8.8\"", "\"1.23456\""))).anyMatch(s -> s.contains("cbs"));
    }

    @Test
    void unknownFieldsAreRejectedByTheMapper() {
        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class,
                () -> mapper.readValue(VALID.replace("}", ",\"campoNovo\":1}"), SimulationRequest.class));
    }
}
