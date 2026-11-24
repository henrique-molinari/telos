package app.telos.simulation;

import app.telos.assumptions.AssumptionModels.Origin;
import app.telos.assumptions.AssumptionModels.RateAssumption;
import app.telos.assumptions.AssumptionModels.Resolution;
import app.telos.assumptions.AssumptionModels.Tax;
import app.telos.assumptions.AssumptionResolver;
import app.telos.engine.EngineClient;
import app.telos.engine.EngineException;
import app.telos.engine.EngineException.Kind;
import app.telos.engine.EngineModels;
import app.telos.engine.EngineModels.Calculation;
import app.telos.engine.EngineModels.EngineError;
import app.telos.engine.EngineModels.GroupIbsCbs;
import app.telos.engine.EngineModels.ItemResult;
import app.telos.engine.EngineModels.Reduction;
import app.telos.engine.EngineModels.Version;
import app.telos.simulation.SimulationModels.CalculationMemory;
import app.telos.simulation.SimulationModels.EngineInfo;
import app.telos.simulation.SimulationModels.IbsLine;
import app.telos.simulation.SimulationModels.ReferenceDate;
import app.telos.simulation.SimulationModels.ResultError;
import app.telos.simulation.SimulationModels.SelectiveLine;
import app.telos.simulation.SimulationModels.SimulationCommand;
import app.telos.simulation.SimulationModels.SimulationResult;
import app.telos.simulation.SimulationModels.TaxLine;
import app.telos.simulation.SimulationModels.Taxes;
import app.telos.simulation.SimulationModels.Totals;
import app.telos.simulation.SimulationModels.UsedAssumption;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Caso de uso: simular CBS, IBS e IS de um item. Fluxo: resolver alíquotas (sem chamar o motor se faltarem) ->
 * chamar o motor pelo adaptador -> interpretar o estado do item -> montar o resultado com premissas, versão,
 * data de referência, memória de cálculo e aviso legal -> guardar no histórico.
 * A Telos não calcula tributo: todos os valores monetários vêm do motor.
 */
@Service
public class SimulationService {

    private static final Logger log = LoggerFactory.getLogger(SimulationService.class);
    private static final String FACT_TIME = "T12:00:00-03:00";

    /** Significado dos códigos do header x-warning-dados-simulados, segundo o OpenAPI do motor 1.7.2. */
    static final Map<Integer, String> ENGINE_WARNING = Map.of(
            1, "Segundo o motor: alíquotas da CBS e do IBS ainda não definidas em lei.",
            2, "Segundo o motor: alíquotas da CBS e do IBS e redutor em compras governamentais ainda não definidos em lei.",
            3, "Segundo o motor: alíquotas da CBS e do IBS, alíquotas e classificações do IS ainda não definidas em lei.",
            4, "Segundo o motor: alíquotas da CBS e do IBS, redutor em compras governamentais fictício, alíquotas e classificações do IS ainda não definidos em lei.",
            5, "Segundo o motor: para o cClassTrib informado a alíquota ainda não foi definida em lei.",
            6, "Segundo o motor: alíquotas informadas pelo usuário; redutor em compras governamentais não definido.");

    private final AssumptionResolver resolver;
    private final EngineClient engine;
    private final SimulationRepository repository;
    private final LegalNotice legalNotice;
    private final Clock clock;
    private final int engineResolvedUntilYear;

    public SimulationService(AssumptionResolver resolver, EngineClient engine, SimulationRepository repository,
                             LegalNotice legalNotice, app.telos.assumptions.AssumptionCatalog catalog) {
        this.resolver = resolver;
        this.engine = engine;
        this.repository = repository;
        this.legalNotice = legalNotice;
        this.clock = Clock.systemUTC();
        this.engineResolvedUntilYear = catalog.engineResolvedUntilYear();
    }

    public SimulationResult simulate(SimulationCommand cmd) {
        int year = cmd.taxEventDate().getYear();
        Resolution resolution = resolver.resolve(year, cmd.rates());

        Calculation calc = engine.calculate(toOperation(cmd, resolution));
        Version version = engine.version();

        ItemResult item = calc.body().objetos().stream().filter(o -> Integer.valueOf(1).equals(o.nObj())).findFirst()
                .orElse(calc.body().objetos().get(0));
        String state = item.estadoItem();
        if (state == null) {
            throw new EngineException(Kind.INVALID_RESPONSE, "O motor devolveu um item sem estado.", null);
        }
        switch (state) {
            case "CALCULADO", "CALCULO_SIMULADO", "NAO_IMPLEMENTADO" -> { }
            case "INCONSISTENCIA_ENTRADA" -> throw new EngineException(Kind.REJECTED,
                    "O motor encontrou inconsistência na entrada.", errorsOf(item), null);
            case "FALHA_TECNICA" -> throw new EngineException(Kind.FAILURE,
                    "O motor sinalizou falha técnica ao calcular o item.", errorsOf(item), null);
            default -> throw new EngineException(Kind.INVALID_RESPONSE, "Estado de item desconhecido: " + state, null);
        }

        List<String> reasons = new ArrayList<>();
        boolean simulated = collectReasons(year, resolution, calc, state, reasons);

        ReferenceDate reference = referenceDate(version);
        EngineModels.IbsCbsGroup ibsCbs = item.tribCalc() == null ? null : item.tribCalc().IBSCBS();
        List<UsedAssumption> assumptions = usedAssumptions(resolution, ibsCbs, version);

        List<ResultError> errors = new ArrayList<>();
        errorsOf(item).forEach(e -> errors.add(new ResultError(e.code(), e.title(), e.pointer(), e.detail())));
        if ("NAO_IMPLEMENTADO".equals(state) && errors.isEmpty()) {
            errors.add(new ResultError("NAO_IMPLEMENTADO", "Cálculo não implementado no motor",
                    null, "O motor oficial ainda não implementa o cálculo deste item. A Telos não cria regra própria."));
        }

        SimulationResult result = new SimulationResult(
                UUID.randomUUID(), Instant.now(clock), year, state, simulated, List.copyOf(reasons),
                taxes(item), totals(calc), List.copyOf(errors), assumptions,
                new EngineInfo(version.versaoApp(), version.versaoDb(), version.descricaoVersaoDb()),
                reference, memory(item),
                legalNotice.fill(version.versaoApp(), parseDate(reference.date())));
        repository.save(cmd, result);
        log.info("Simulação {} concluída: estado={} simulada={}", result.id(), state, simulated);
        return result;
    }

    public Optional<SimulationResult> find(UUID id) {
        return repository.find(id);
    }

    // ---- entrada do motor ----

    EngineModels.Operation toOperation(SimulationCommand cmd, Resolution resolution) {
        EngineModels.SelectiveTax is = cmd.selectiveTax() == null ? null : new EngineModels.SelectiveTax(
                cmd.selectiveTax().cst(), cmd.selectiveTax().cClassTrib(), plain(cmd.selectiveTax().amount()),
                plain(cmd.selectiveTax().quantity()), cmd.selectiveTax().unit());

        EngineModels.NominalRates rates = null;
        if (resolution.origin() != Origin.ENGINE) {
            EngineModels.SelectiveRates isRates = null;
            BigDecimal adValorem = resolution.rate(Tax.IS_AD_VALOREM).map(RateAssumption::value).orElse(null);
            BigDecimal adRem = resolution.rate(Tax.IS_AD_REM).map(RateAssumption::value).orElse(null);
            if (adValorem != null || adRem != null) {
                isRates = new EngineModels.SelectiveRates(plain(adValorem), plain(adRem));
            }
            rates = new EngineModels.NominalRates(
                    plain(resolution.rate(Tax.CBS).orElseThrow().value()),
                    plain(resolution.rate(Tax.IBS_STATE).orElseThrow().value()),
                    plain(resolution.rate(Tax.IBS_MUNICIPAL).orElseThrow().value()),
                    isRates);
        }
        EngineModels.Item item = new EngineModels.Item(1, blankToNull(cmd.ncm()), blankToNull(cmd.nbs()), cmd.cst(),
                cmd.cClassTrib(), plain(cmd.amount()), plain(cmd.quantity()), blankToNull(cmd.unit()), is, rates);
        return new EngineModels.Operation(UUID.randomUUID().toString().replace("-", ""), "1.0.0",
                cmd.taxEventDate() + FACT_TIME, cmd.municipalityCode(), cmd.uf(), List.of(item));
    }

    /** Evita notação científica ao serializar (escala negativa) sem alterar o valor. */
    static BigDecimal plain(BigDecimal v) {
        if (v == null) {
            return null;
        }
        return v.scale() < 0 ? v.setScale(0) : v;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    // ---- saída ----

    private boolean collectReasons(int year, Resolution resolution, Calculation calc, String state, List<String> reasons) {
        boolean simulated = false;
        if (resolution.origin() == Origin.REQUEST) {
            reasons.add("Alíquotas informadas por você na simulação (premissa).");
            simulated = true;
        } else if (resolution.origin() == Origin.TABLE) {
            reasons.add("Alíquotas da tabela de premissas da Telos para " + year + " (ver status de cada alíquota).");
            simulated = true;
        }
        if (year > engineResolvedUntilYear) {
            reasons.add("Fatos geradores a partir de " + (engineResolvedUntilYear + 1)
                    + " são sempre apresentados como simulação: a legislação ainda está em regulamentação.");
            simulated = true;
        }
        if (calc.simulationWarningCode() != null) {
            reasons.add(ENGINE_WARNING.getOrDefault(calc.simulationWarningCode(),
                    "O motor sinalizou dados simulados (código " + calc.simulationWarningCode() + ")."));
            simulated = true;
        }
        if ("CALCULO_SIMULADO".equals(state)) {
            if (!simulated) {
                reasons.add("O motor classificou este cálculo como simulado.");
            }
            simulated = true;
        }
        return simulated;
    }

    private static ReferenceDate referenceDate(Version version) {
        if (version.dataVersaoDb() != null && parseDate(version.dataVersaoDb()) != null) {
            return new ReferenceDate(version.dataVersaoDb(), "ENGINE_DATABASE");
        }
        return new ReferenceDate(null, "A_VERIFICAR");
    }

    private static LocalDate parseDate(String s) {
        if (s == null) {
            return null;
        }
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static List<EngineError> errorsOf(ItemResult item) {
        return item.erros() == null ? List.of() : item.erros();
    }

    private static List<UsedAssumption> usedAssumptions(Resolution resolution, EngineModels.IbsCbsGroup ibsCbs,
                                                        Version version) {
        List<UsedAssumption> out = new ArrayList<>();
        if (resolution.origin() == Origin.ENGINE) {
            if (ibsCbs == null || ibsCbs.gIBSCBS() == null) {
                return out;
            }
            String source = "Alíquotas de referência do motor oficial, versão " + version.versaoApp() + ", base "
                    + version.versaoDb() + " de " + version.dataVersaoDb();
            GroupIbsCbs g = ibsCbs.gIBSCBS();
            if (g.gCBS() != null) {
                out.add(engineRate("CBS", g.gCBS().pCBS(), source));
            }
            if (g.gIBSUF() != null) {
                out.add(engineRate("IBS_STATE", g.gIBSUF().pIBSUF(), source));
            }
            if (g.gIBSMun() != null) {
                out.add(engineRate("IBS_MUNICIPAL", g.gIBSMun().pIBSMun(), source));
            }
            return out;
        }
        for (RateAssumption a : resolution.rates()) {
            out.add(new UsedAssumption(a.tax().name(), a.value().toPlainString(), a.source(), a.sourceUrl(),
                    a.sourceDate() == null ? null : a.sourceDate().toString(), a.status().name(),
                    resolution.origin().name()));
        }
        return out;
    }

    private static UsedAssumption engineRate(String tax, String value, String source) {
        return new UsedAssumption(tax, value, source, null, null, "referencia_do_motor", Origin.ENGINE.name());
    }

    private static Taxes taxes(ItemResult item) {
        if (item.tribCalc() == null) {
            return null;
        }
        TaxLine cbs = null;
        IbsLine ibs = null;
        SelectiveLine is = null;
        EngineModels.IbsCbsGroup ic = item.tribCalc().IBSCBS();
        if (ic != null && ic.gIBSCBS() != null) {
            GroupIbsCbs g = ic.gIBSCBS();
            String base = g.vBC();
            if (g.gCBS() != null) {
                cbs = line(base, g.gCBS().pCBS(), g.gCBS().gRed(), g.gCBS().vCBS());
            }
            TaxLine state = g.gIBSUF() == null ? null : line(base, g.gIBSUF().pIBSUF(), g.gIBSUF().gRed(), g.gIBSUF().vIBSUF());
            TaxLine mun = g.gIBSMun() == null ? null : line(base, g.gIBSMun().pIBSMun(), g.gIBSMun().gRed(), g.gIBSMun().vIBSMun());
            ibs = new IbsLine(state, mun, g.vIBS());
        }
        EngineModels.IsGroup ig = item.tribCalc().IS();
        if (ig != null) {
            is = new SelectiveLine(ig.vBCIS(), ig.pIS(), ig.adRemIS(), ig.vIS());
        }
        return new Taxes(cbs, ibs, is);
    }

    private static TaxLine line(String base, String rate, Reduction red, String amount) {
        return new TaxLine(base, rate, red == null ? null : red.pRedAliq(), red == null ? rate : red.pAliqEfet(), amount);
    }

    private static Totals totals(Calculation calc) {
        var total = calc.body().total();
        if (total == null || total.tribCalc() == null) {
            return null;
        }
        var ibsCbs = total.tribCalc().IBSCBSTot();
        String is = total.tribCalc().ISTot() == null ? null : total.tribCalc().ISTot().vIS();
        if (ibsCbs == null) {
            return new Totals(null, null, null, is);
        }
        return new Totals(ibsCbs.vBCIBSCBS(), ibsCbs.gCBS() == null ? null : ibsCbs.gCBS().vCBS(),
                ibsCbs.gIBS() == null ? null : ibsCbs.gIBS().vIBS(), is);
    }

    private static CalculationMemory memory(ItemResult item) {
        if (item.tribCalc() == null) {
            return null;
        }
        var ic = item.tribCalc().IBSCBS();
        var is = item.tribCalc().IS();
        var m = ic == null ? null : ic.memoriaCalculo();
        if (m == null && is == null) {
            return null;
        }
        return new CalculationMemory(m == null ? null : m.cbs(), m == null ? null : m.ibsUF(),
                m == null ? null : m.ibsMun(), is == null ? null : is.memoriaCalculo());
    }
}
