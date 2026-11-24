package app.telos.assumptions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.telos.assumptions.AssumptionModels.Origin;
import app.telos.assumptions.AssumptionModels.RequestRates;
import app.telos.assumptions.AssumptionModels.Resolution;
import app.telos.assumptions.AssumptionModels.Status;
import app.telos.assumptions.AssumptionModels.Tax;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

/** Valores SINTÉTICOS de teste (ano 2030 fictício na tabela); não são alíquotas oficiais. */
class AssumptionResolverTest {

    @TempDir
    Path dir;

    private AssumptionResolver resolver;

    @BeforeEach
    void setUp() throws Exception {
        Files.writeString(dir.resolve("2030.json"), """
                {"year":2030,"assumptions":[
                 {"tax":"CBS","value":"1.5","source":"sintético","sourceDate":"2026-01-01","status":"premissa"},
                 {"tax":"IBS_STATE","value":"2.5","source":"sintético","sourceDate":"2026-01-01","status":"premissa"},
                 {"tax":"IBS_MUNICIPAL","value":"0.5","source":"sintético","sourceDate":"2026-01-01","status":"definitiva"}]}
                """);
        resolver = new AssumptionResolver(new AssumptionCatalog(new AssumptionProperties(dir.toString(), 2026),
                JsonMapper.builder().build()));
    }

    private static RequestRates rates(String cbs, String state, String mun) {
        return new RequestRates(cbs == null ? null : new BigDecimal(cbs), state == null ? null : new BigDecimal(state),
                mun == null ? null : new BigDecimal(mun), null, null);
    }

    @Test
    void engineYearWithoutRatesUsesEngine() {
        Resolution r = resolver.resolve(2026, null);
        assertThat(r.origin()).isEqualTo(Origin.ENGINE);
        assertThat(r.rates()).isEmpty();
    }

    @Test
    void engineYearWithRatesIsRejected() {
        assertThatThrownBy(() -> resolver.resolve(2026, rates("1", "1", "1")))
                .isInstanceOf(AssumptionException.NotAllowed.class).extracting("code").isEqualTo("ALIQUOTAS_NAO_PERMITIDAS");
    }

    @Test
    void earlierYearsAlsoUseEngine() {
        assertThat(resolver.resolve(2025, null).origin()).isEqualTo(Origin.ENGINE);
    }

    @Test
    void yearWithoutTableAndWithoutRatesIsMissing() {
        assertThatThrownBy(() -> resolver.resolve(2027, null))
                .isInstanceOf(AssumptionException.Missing.class).extracting("code").isEqualTo("PREMISSA_AUSENTE");
        assertThatThrownBy(() -> resolver.resolve(2027, new RequestRates(null, null, null, null, null)))
                .isInstanceOf(AssumptionException.Missing.class);
    }

    @Test
    void requestRatesAreMarkedAsPremise() {
        Resolution r = resolver.resolve(2027, rates("10", "5", "2"));
        assertThat(r.origin()).isEqualTo(Origin.REQUEST);
        assertThat(r.rates()).allSatisfy(a -> assertThat(a.status()).isEqualTo(Status.premissa));
        assertThat(r.rate(Tax.CBS).orElseThrow().value()).isEqualByComparingTo("10");
    }

    @Test
    void requestRatesTakePrecedenceOverTable() {
        Resolution r = resolver.resolve(2030, rates("9", "9", "9"));
        assertThat(r.origin()).isEqualTo(Origin.REQUEST);
    }

    @Test
    void incompleteRequestRatesAreRejected() {
        assertThatThrownBy(() -> resolver.resolve(2027, rates("10", null, "2")))
                .isInstanceOf(AssumptionException.Incomplete.class);
    }

    @Test
    void tableYearUsesTable() {
        Resolution r = resolver.resolve(2030, null);
        assertThat(r.origin()).isEqualTo(Origin.TABLE);
        assertThat(r.rate(Tax.IBS_MUNICIPAL).orElseThrow().status()).isEqualTo(Status.definitiva);
    }
}
