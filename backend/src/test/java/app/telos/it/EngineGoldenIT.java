package app.telos.it;

import static org.assertj.core.api.Assertions.assertThat;

import app.telos.engine.EngineClient;
import app.telos.engine.EngineModels.Calculation;
import app.telos.engine.EngineModels.ItemResult;
import app.telos.engine.EngineModels.Observability;
import app.telos.engine.EngineModels.Operation;
import app.telos.engine.EngineProperties;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

/**
 * Testes golden: a saída do adaptador, contra o motor real em contêiner, deve reproduzir (a) os valores publicados em
 * docs/exemplos.md do repositório do motor (tag 1.7.2) e (b) as respostas reais capturadas em src/test/resources/golden
 * (ver README de lá). Se o motor for atualizado e algo mudar, registre a diferença em docs/API_MOTOR.md.
 */
@Tag("integration")
class EngineGoldenIT {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final Path GOLDEN = Path.of("src", "test", "resources", "golden");
    private static EngineClient client;

    @BeforeAll
    static void setUp() {
        var factory = new JdkClientHttpRequestFactory(java.net.http.HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(30));
        RestClient rc = RestClient.builder().baseUrl(TestInfra.engineBaseUrl()).requestFactory(factory).build();
        client = new EngineClient(rc, MAPPER, new EngineProperties(TestInfra.engineBaseUrl(), Duration.ofSeconds(3),
                Duration.ofSeconds(30), Duration.ofMinutes(1)));
    }

    private static String read(String file) throws IOException {
        return Files.readString(GOLDEN.resolve(file), StandardCharsets.UTF_8);
    }

    @Test
    void docsExampleReproducesPublishedValues() throws IOException {
        Operation op = MAPPER.readValue(read("exemplo-docs-operacao.json"), Operation.class);
        Calculation calc = client.calculate(op);

        assertThat(calc.simulationWarningCode()).isEqualTo(6);
        assertThat(calc.body().objetos()).extracting(ItemResult::estadoItem)
                .containsExactly("CALCULO_SIMULADO", "CALCULO_SIMULADO", "CALCULO_SIMULADO", "INCONSISTENCIA_ENTRADA");

        // Item 3 (educação, redução de 60%): valores de docs/exemplos.md
        var g3 = calc.body().objetos().get(2).tribCalc().IBSCBS().gIBSCBS();
        assertThat(g3.vBC()).isEqualTo("1200.00");
        assertThat(g3.gCBS().pCBS()).isEqualTo("8.80");
        assertThat(g3.gCBS().gRed().pRedAliq()).isEqualTo("60.00");
        assertThat(g3.gCBS().gRed().pAliqEfet()).isEqualTo("3.52");
        assertThat(g3.gCBS().vCBS()).isEqualTo("42.24");
        assertThat(g3.gIBSUF().vIBSUF()).isEqualTo("0.24");
        assertThat(g3.gIBSMun().vIBSMun()).isEqualTo("0.24");
        assertThat(g3.vIBS()).isEqualTo("0.48");

        // Item 4: erro proposital REG-011
        var errors = calc.body().objetos().get(3).erros();
        assertThat(errors).extracting("code").containsExactly("REG-011");
        assertThat(errors.get(0).pointer()).isEqualTo("#/itens/3/ncm");

        // Totais de docs/exemplos.md
        var total = calc.body().total().tribCalc();
        assertThat(total.ISTot().vIS()).isEqualTo("15.00");
        assertThat(total.IBSCBSTot().vBCIBSCBS()).isEqualTo("1465.00");
        assertThat(total.IBSCBSTot().gIBS().vIBS()).isEqualTo("0.64");
        assertThat(total.IBSCBSTot().gCBS().vCBS()).isEqualTo("56.76");
    }

    @Test
    void docsExampleMatchesCapturedRealResponse() throws IOException {
        Operation op = MAPPER.readValue(read("exemplo-docs-operacao.json"), Operation.class);
        Observability live = client.calculate(op).body();
        Observability captured = MAPPER.readValue(read("exemplo-docs-observabilidade-resposta.json"), Observability.class);

        assertThat(live.total()).isEqualTo(captured.total());
        assertThat(live.objetos()).hasSameSizeAs(captured.objetos());
        for (int i = 0; i < captured.objetos().size(); i++) {
            ItemResult a = live.objetos().get(i);
            ItemResult b = captured.objetos().get(i);
            assertThat(a.estadoItem()).isEqualTo(b.estadoItem());
            assertThat(a.tribCalc()).isEqualTo(b.tribCalc());
        }
    }

    @Test
    void singleItem2026MatchesCapturedResponseAndHasNoSimulationHeader() throws IOException {
        Operation op = MAPPER.readValue(read("operacao-2026-um-item.json"), Operation.class);
        Calculation calc = client.calculate(op);
        Observability captured = MAPPER.readValue(read("operacao-2026-um-item-resposta.json"), Observability.class);

        assertThat(calc.simulationWarningCode()).isNull();
        assertThat(calc.body().objetos().get(0).estadoItem()).isEqualTo("CALCULADO");
        assertThat(calc.body().objetos().get(0).tribCalc()).isEqualTo(captured.objetos().get(0).tribCalc());
        assertThat(calc.body().total()).isEqualTo(captured.total());
    }

    @Test
    void versionAndClassificationsComeFromTheEngine() {
        var v = client.version();
        assertThat(v.versaoApp()).isEqualTo("1.7.2");
        assertThat(v.dataVersaoDb()).matches("\\d{4}-\\d{2}-\\d{2}");
        var list = client.classifications(LocalDate.of(2026, 6, 10));
        assertThat(list).isNotEmpty();
        assertThat(list).anySatisfy(c -> assertThat(c.classificacoesTributarias()).extracting("codigo").contains("000001"));
    }
}
