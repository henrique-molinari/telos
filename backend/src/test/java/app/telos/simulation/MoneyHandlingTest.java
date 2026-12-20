package app.telos.simulation;

import static org.assertj.core.api.Assertions.assertThat;

import app.telos.engine.EngineModels.Item;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Random;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/** Dinheiro em BigDecimal: a Telos não arredonda nem altera valores; o arredondamento é do motor oficial. */
class MoneyHandlingTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void plainKeepsValueAndNeverUsesNegativeScale() {
        assertThat(SimulationService.plain(null)).isNull();
        BigDecimal sci = new BigDecimal("1E+3");
        assertThat(sci.scale()).isNegative();
        BigDecimal fixed = SimulationService.plain(sci);
        assertThat(fixed).isEqualByComparingTo("1000");
        assertThat(fixed.scale()).isGreaterThanOrEqualTo(0);
        assertThat(fixed.toString()).doesNotContain("E");
    }

    @Test
    void propertyPlainNeverChangesNumericValueAndKeepsScaleWhenNonNegative() {
        Random rnd = new Random(42);
        for (int i = 0; i < 5_000; i++) {
            BigDecimal v = new BigDecimal(new java.math.BigInteger(40, rnd), rnd.nextInt(9) - 3);
            BigDecimal out = SimulationService.plain(v);
            assertThat(out).isEqualByComparingTo(v);
            assertThat(out.scale()).isGreaterThanOrEqualTo(0);
            if (v.scale() >= 0) {
                assertThat(out.scale()).isEqualTo(v.scale());
            }
        }
    }

    @Test
    void serializationKeepsTrailingZerosAndPrecision() {
        Item item = new Item(1, "10063021", null, "000", "000001", new BigDecimal("100.00"), new BigDecimal("0.1000"),
                "UN", null, null);
        String json = mapper.writeValueAsString(item);
        assertThat(json).contains("\"baseCalculo\":100.00").contains("\"quantidade\":0.1000");
        // 0,1 + 0,2 em BigDecimal é exato (em double daria 0.30000000000000004)
        assertThat(new BigDecimal("0.1").add(new BigDecimal("0.2"))).isEqualByComparingTo("0.3");
    }

    @Test
    void decimalStringsFromEngineAreNotReinterpreted() {
        // O motor devolve strings já arredondadas; a Telos as repassa sem converter para número.
        String raw = "{\"nObj\":1,\"estadoItem\":\"CALCULADO\",\"tribCalc\":{\"IBSCBS\":{\"gIBSCBS\":{\"vBC\":\"1200.00\","
                + "\"gCBS\":{\"pCBS\":\"8.80\",\"vCBS\":\"42.24\"}}}}}";
        var item = mapper.readValue(raw, app.telos.engine.EngineModels.ItemResult.class);
        assertThat(item.tribCalc().IBSCBS().gIBSCBS().gCBS().vCBS()).isEqualTo("42.24");
        assertThat(item.tribCalc().IBSCBS().gIBSCBS().gCBS().pCBS()).isEqualTo("8.80");
    }

    @Test
    void roundingModeOfTheReferenceIsExplicitHalfUpForDocumentationOnly() {
        // A Telos não arredonda tributos. Este teste documenta, com modo explícito, que 0,125 -> 0,13 em HALF_UP e
        // 0,12 em HALF_EVEN, para lembrar que qualquer arredondamento próprio exigiria modo explícito (arredondamento sempre explícito).
        BigDecimal v = new BigDecimal("0.125");
        assertThat(v.setScale(2, RoundingMode.HALF_UP)).isEqualByComparingTo("0.13");
        assertThat(v.setScale(2, RoundingMode.HALF_EVEN)).isEqualByComparingTo("0.12");
    }
}
