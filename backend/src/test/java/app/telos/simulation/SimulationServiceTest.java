package app.telos.simulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.telos.assumptions.AssumptionCatalog;
import app.telos.assumptions.AssumptionException;
import app.telos.assumptions.AssumptionModels.RequestRates;
import app.telos.assumptions.AssumptionProperties;
import app.telos.assumptions.AssumptionResolver;
import app.telos.engine.EngineClient;
import app.telos.engine.EngineException;
import app.telos.engine.EngineModels.Calculation;
import app.telos.engine.EngineModels.Observability;
import app.telos.engine.EngineModels.Operation;
import app.telos.engine.EngineModels.Version;
import app.telos.simulation.SimulationModels.SimulationCommand;
import app.telos.simulation.SimulationModels.SimulationResult;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

/** Caso de uso com o adaptador simulado (respostas montadas à mão, sintéticas); o motor real é coberto nos *IT. */
class SimulationServiceTest {

    @TempDir
    Path emptyAssumptions;

    private final JsonMapper mapper = JsonMapper.builder().build();
    private EngineClient engine;
    private SimulationRepository repository;
    private SimulationService service;

    @BeforeEach
    void setUp() {
        engine = mock(EngineClient.class);
        repository = mock(SimulationRepository.class);
        var catalog = new AssumptionCatalog(new AssumptionProperties(emptyAssumptions.toString(), 2026), mapper);
        service = new SimulationService(new AssumptionResolver(catalog), engine, repository, new LegalNotice(), catalog);
        when(engine.version()).thenReturn(new Version("offline", "2026-11-09", "1.7.2", "descrição da base", "1.7.2", "V0073"));
    }

    private Observability obs(String state, String extra) {
        String json = "{\"objetos\":[{\"nObj\":1,\"estadoItem\":\"" + state + "\"" + extra + "}],\"total\":{\"tribCalc\":{"
                + "\"IBSCBSTot\":{\"vBCIBSCBS\":\"1000.00\",\"gIBS\":{\"vIBS\":\"1.00\"},\"gCBS\":{\"vCBS\":\"9.00\"}}}}}";
        return mapper.readValue(json, Observability.class);
    }

    private static final String TAXES = ",\"tribCalc\":{\"IBSCBS\":{\"CST\":\"000\",\"cClassTrib\":\"000001\",\"gIBSCBS\":{"
            + "\"vBC\":\"1000.00\",\"gIBSUF\":{\"pIBSUF\":\"0.10\",\"vIBSUF\":\"1.00\"},\"gIBSMun\":{\"pIBSMun\":\"0.00\","
            + "\"vIBSMun\":\"0.00\"},\"vIBS\":\"1.00\",\"gCBS\":{\"pCBS\":\"0.90\",\"vCBS\":\"9.00\"}},"
            + "\"memoriaCalculo\":{\"cbs\":\"memória cbs\",\"ibsUF\":\"memória uf\",\"ibsMun\":\"memória mun\"}}}";

    private static SimulationCommand cmd(String date, RequestRates rates) {
        return new SimulationCommand(LocalDate.parse(date), "RS", 4314902, "10063021", null, "000", "000001",
                new BigDecimal("1000.00"), new BigDecimal("1"), "UN", null, rates);
    }

    private void engineReturns(Observability body, Integer warning) {
        when(engine.calculate(any())).thenReturn(new Calculation(body, warning, "1.7.2", "V0073"));
    }

    @Test
    void calculatedItemIn2026IsNotSimulated() {
        engineReturns(obs("CALCULADO", TAXES), null);
        SimulationResult r = service.simulate(cmd("2026-06-10", null));
        assertThat(r.itemState()).isEqualTo("CALCULADO");
        assertThat(r.simulated()).isFalse();
        assertThat(r.simulationReasons()).isEmpty();
        assertThat(r.taxes().cbs().amount()).isEqualTo("9.00");
        assertThat(r.taxes().ibs().state().rate()).isEqualTo("0.10");
        assertThat(r.totals().cbs()).isEqualTo("9.00");
        assertThat(r.calculationMemory().cbs()).isEqualTo("memória cbs");
        assertThat(r.referenceDate().date()).isEqualTo("2026-11-09");
        assertThat(r.referenceDate().origin()).isEqualTo("ENGINE_DATABASE");
        assertThat(r.engine().version()).isEqualTo("1.7.2");
        assertThat(r.legalNotice()).contains("1.7.2").contains("09/11/2026");
        assertThat(r.assumptions()).extracting("tax").containsExactly("CBS", "IBS_STATE", "IBS_MUNICIPAL");
        assertThat(r.assumptions()).allSatisfy(a -> assertThat(a.origin()).isEqualTo("ENGINE"));
        verify(repository).save(any(), any());
    }

    @Test
    void in2026NoNominalRatesAreSentToEngine() {
        engineReturns(obs("CALCULADO", TAXES), null);
        service.simulate(cmd("2026-06-10", null));
        ArgumentCaptor<Operation> op = ArgumentCaptor.forClass(Operation.class);
        verify(engine).calculate(op.capture());
        assertThat(op.getValue().itens().get(0).aliquotasNominais()).isNull();
        assertThat(op.getValue().dhFatoGerador()).isEqualTo("2026-06-10T12:00:00-03:00");
        assertThat(op.getValue().itens()).hasSize(1);
    }

    @Test
    void requestRatesIn2027AreSentAndMarkedAsSimulation() {
        engineReturns(obs("CALCULO_SIMULADO", TAXES), 6);
        var rates = new RequestRates(new BigDecimal("10.0"), new BigDecimal("5.0"), new BigDecimal("2.0"), null, null);
        SimulationResult r = service.simulate(cmd("2027-03-10", rates));
        ArgumentCaptor<Operation> op = ArgumentCaptor.forClass(Operation.class);
        verify(engine).calculate(op.capture());
        assertThat(op.getValue().itens().get(0).aliquotasNominais().cbs()).isEqualByComparingTo("10.0");
        assertThat(r.simulated()).isTrue();
        assertThat(r.simulationReasons()).hasSize(3);
        assertThat(r.assumptions()).allSatisfy(a -> {
            assertThat(a.status()).isEqualTo("premissa");
            assertThat(a.origin()).isEqualTo("REQUEST");
        });
    }

    @Test
    void missingPremiseBlocksBeforeCallingEngine() {
        assertThatThrownBy(() -> service.simulate(cmd("2027-03-10", null)))
                .isInstanceOf(AssumptionException.Missing.class);
        verify(engine, never()).calculate(any());
        verify(repository, never()).save(any(), any());
    }

    @Test
    void notImplementedIsShownAsLegitimateResult() {
        engineReturns(obs("NAO_IMPLEMENTADO", ""), null);
        SimulationResult r = service.simulate(cmd("2026-06-10", null));
        assertThat(r.itemState()).isEqualTo("NAO_IMPLEMENTADO");
        assertThat(r.taxes()).isNull();
        assertThat(r.errors()).extracting("code").containsExactly("NAO_IMPLEMENTADO");
        verify(repository).save(any(), any());
    }

    @Test
    void inputInconsistencyBecomesRejectionWithEngineErrorsAndIsNotSaved() {
        engineReturns(obs("INCONSISTENCIA_ENTRADA", ",\"erros\":[{\"code\":\"REG-011\",\"title\":\"NCM não vinculada\","
                + "\"pointer\":\"#/itens/0/ncm\",\"detail\":\"d\"}]"), null);
        assertThatThrownBy(() -> service.simulate(cmd("2026-06-10", null))).isInstanceOfSatisfying(EngineException.class, e -> {
            assertThat(e.kind()).isEqualTo(EngineException.Kind.REJECTED);
            assertThat(e.engineErrors()).extracting("code").containsExactly("REG-011");
        });
        verify(repository, never()).save(any(), any());
    }

    @Test
    void technicalFailureAndUnknownStateAreErrors() {
        engineReturns(obs("FALHA_TECNICA", ""), null);
        assertThatThrownBy(() -> service.simulate(cmd("2026-06-10", null))).isInstanceOfSatisfying(EngineException.class,
                e -> assertThat(e.kind()).isEqualTo(EngineException.Kind.FAILURE));
        engineReturns(obs("ESTADO_NOVO", ""), null);
        assertThatThrownBy(() -> service.simulate(cmd("2026-06-10", null))).isInstanceOfSatisfying(EngineException.class,
                e -> assertThat(e.kind()).isEqualTo(EngineException.Kind.INVALID_RESPONSE));
    }

    @Test
    void engineWarningMarksSimulationEvenWhenStateIsCalculated() {
        engineReturns(obs("CALCULADO", TAXES), 5);
        SimulationResult r = service.simulate(cmd("2026-06-10", null));
        assertThat(r.simulated()).isTrue();
        assertThat(r.simulationReasons()).anyMatch(s -> s.contains("cClassTrib"));
    }

    @Test
    void unknownReferenceDateIsAVerificar() {
        when(engine.version()).thenReturn(new Version("offline", null, "1.7.2", "d", "1.7.2", "V0073"));
        engineReturns(obs("CALCULADO", TAXES), null);
        SimulationResult r = service.simulate(cmd("2026-06-10", null));
        assertThat(r.referenceDate().origin()).isEqualTo("A_VERIFICAR");
        assertThat(r.legalNotice()).contains("A VERIFICAR");
    }
}
