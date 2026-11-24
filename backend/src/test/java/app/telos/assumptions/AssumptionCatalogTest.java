package app.telos.assumptions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.telos.assumptions.AssumptionModels.Status;
import app.telos.assumptions.AssumptionModels.Tax;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

/** Carga e validação dos arquivos de premissas. Todos os valores abaixo são SINTÉTICOS, só para teste. */
class AssumptionCatalogTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-23T12:00:00Z"), ZoneOffset.UTC);
    private final JsonMapper mapper = JsonMapper.builder().build();

    @TempDir
    Path dir;

    private static String file(int year, String rates) {
        return "{\"year\":" + year + ",\"assumptions\":[" + rates + "]}";
    }

    private static String rate(String tax, String value, String status) {
        return "{\"tax\":\"" + tax + "\",\"value\":\"" + value + "\",\"source\":\"Fonte sintética de teste\","
                + "\"sourceUrl\":\"https://exemplo.invalido/teste\",\"sourceDate\":\"2026-11-01\",\"status\":\"" + status + "\"}";
    }

    private static String threeRates() {
        return rate("CBS", "1.5", "premissa") + "," + rate("IBS_STATE", "2.5", "premissa") + ","
                + rate("IBS_MUNICIPAL", "0.5", "definitiva");
    }

    private AssumptionCatalog load() {
        return new AssumptionCatalog(new AssumptionProperties(dir.toString(), 2026), mapper, CLOCK);
    }

    private void write(String name, String content) throws IOException {
        Files.writeString(dir.resolve(name), content);
    }

    @Test
    void emptyDirectoryHasNoYears() {
        assertThat(load().years()).isEmpty();
        assertThat(load().forYear(2027)).isEmpty();
    }

    @Test
    void loadsValidYear() throws IOException {
        write("2030.json", file(2030, threeRates()));
        AssumptionCatalog catalog = load();
        assertThat(catalog.years()).containsExactly(2030);
        var y = catalog.forYear(2030).orElseThrow();
        assertThat(y.rate(Tax.CBS).orElseThrow().value()).isEqualByComparingTo("1.5");
        assertThat(y.rate(Tax.IBS_MUNICIPAL).orElseThrow().status()).isEqualTo(Status.definitiva);
        assertThat(catalog.latestSourceDate()).hasValueSatisfying(d -> assertThat(d.toString()).isEqualTo("2026-11-01"));
    }

    @Test
    void ignoresNonJsonFiles() throws IOException {
        write("README.md", "# texto");
        assertThat(load().years()).isEmpty();
    }

    @Test
    void missingDirectoryFails() {
        var props = new AssumptionProperties(dir.resolve("nao-existe").toString(), 2026);
        assertThatThrownBy(() -> new AssumptionCatalog(props, mapper, CLOCK))
                .isInstanceOf(AssumptionException.InvalidFile.class).hasMessageContaining("não existe");
    }

    @Test
    void fileNameMustBeYear() throws IOException {
        write("aliquotas.json", file(2030, threeRates()));
        assertThatThrownBy(this::load).hasMessageContaining("{ano}.json");
    }

    @Test
    void yearInContentMustMatchFileName() throws IOException {
        write("2030.json", file(2031, threeRates()));
        assertThatThrownBy(this::load).hasMessageContaining("difere");
    }

    @Test
    void engineYearsAreRejected() throws IOException {
        write("2026.json", file(2026, threeRates()));
        assertThatThrownBy(this::load).hasMessageContaining("vêm do motor");
    }

    @Test
    void requiresThreeEngineTaxes() throws IOException {
        write("2030.json", file(2030, rate("CBS", "1.5", "premissa")));
        assertThatThrownBy(this::load).hasMessageContaining("faltam tributos obrigatórios");
    }

    @Test
    void rejectsDuplicateTax() throws IOException {
        write("2030.json", file(2030, threeRates() + "," + rate("CBS", "2", "premissa")));
        assertThatThrownBy(this::load).hasMessageContaining("repetido");
    }

    @Test
    void rejectsValueOutOfRangeAndNonDecimal() throws IOException {
        write("2030.json", file(2030, rate("CBS", "100.01", "premissa") + "," + rate("IBS_STATE", "1", "premissa") + ","
                + rate("IBS_MUNICIPAL", "1", "premissa")));
        assertThatThrownBy(this::load).hasMessageContaining("intervalo");
        write("2030.json", file(2030, rate("CBS", "-1", "premissa") + "," + rate("IBS_STATE", "1", "premissa") + ","
                + rate("IBS_MUNICIPAL", "1", "premissa")));
        assertThatThrownBy(this::load).hasMessageContaining("intervalo");
        write("2030.json", file(2030, rate("CBS", "oito", "premissa") + "," + rate("IBS_STATE", "1", "premissa") + ","
                + rate("IBS_MUNICIPAL", "1", "premissa")));
        assertThatThrownBy(this::load).hasMessageContaining("não é um decimal");
    }

    @Test
    void rejectsInvalidStatusTaxAndDates() throws IOException {
        write("2030.json", file(2030, rate("CBS", "1", "talvez") + "," + rate("IBS_STATE", "1", "premissa") + ","
                + rate("IBS_MUNICIPAL", "1", "premissa")));
        assertThatThrownBy(this::load).hasMessageContaining("status");
        write("2030.json", file(2030, rate("PIS", "1", "premissa")));
        assertThatThrownBy(this::load).hasMessageContaining("tributo inválido");
        String future = rate("CBS", "1", "premissa").replace("2026-11-01", "2027-01-01");
        write("2030.json", file(2030, future + "," + rate("IBS_STATE", "1", "premissa") + "," + rate("IBS_MUNICIPAL", "1", "premissa")));
        assertThatThrownBy(this::load).hasMessageContaining("futuro");
        String badDate = rate("CBS", "1", "premissa").replace("2026-11-01", "ontem");
        write("2030.json", file(2030, badDate + "," + rate("IBS_STATE", "1", "premissa") + "," + rate("IBS_MUNICIPAL", "1", "premissa")));
        assertThatThrownBy(this::load).hasMessageContaining("AAAA-MM-DD");
    }

    @Test
    void rejectsMissingSourceAndInsecureUrl() throws IOException {
        String noSource = rate("CBS", "1", "premissa").replace("Fonte sintética de teste", " ");
        write("2030.json", file(2030, noSource + "," + rate("IBS_STATE", "1", "premissa") + "," + rate("IBS_MUNICIPAL", "1", "premissa")));
        assertThatThrownBy(this::load).hasMessageContaining("fonte oficial");
        String http = rate("CBS", "1", "premissa").replace("https://", "http://");
        write("2030.json", file(2030, http + "," + rate("IBS_STATE", "1", "premissa") + "," + rate("IBS_MUNICIPAL", "1", "premissa")));
        assertThatThrownBy(this::load).hasMessageContaining("https://");
    }

    @Test
    void rejectsBrokenJsonUnknownFieldsAndEmptyList() throws IOException {
        write("2030.json", "{ não é json");
        assertThatThrownBy(this::load).isInstanceOf(AssumptionException.InvalidFile.class).hasMessageContaining("ilegível");
        write("2030.json", "{\"year\":2030,\"extra\":1,\"assumptions\":[]}");
        assertThatThrownBy(this::load).hasMessageContaining("ilegível");
        write("2030.json", "{\"year\":2030,\"assumptions\":[]}");
        assertThatThrownBy(this::load).hasMessageContaining("ausente ou vazia");
    }
}
