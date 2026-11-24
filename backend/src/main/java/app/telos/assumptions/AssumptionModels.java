package app.telos.assumptions;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Tipos da tabela de premissas de alíquotas (ADR-0003). Alíquotas em percentual (8,8 = 8,8%). */
public final class AssumptionModels {

    private AssumptionModels() {
    }

    public enum Tax {
        CBS, IBS_STATE, IBS_MUNICIPAL, IS_AD_VALOREM, IS_AD_REM;

        /** Tributos que o motor exige a partir de 2027 (REG-037: cbs, ibsEstadual e ibsMunicipal juntos). */
        public boolean requiredByEngine() {
            return this == CBS || this == IBS_STATE || this == IBS_MUNICIPAL;
        }
    }

    public enum Status {
        /** Publicada em norma vigente. */
        definitiva,
        /** Estimativa, proposta ou valor informado pelo usuário. */
        premissa
    }

    public enum Origin {
        /** Até o ano de corte, o motor resolve as alíquotas (referência do próprio motor). */
        ENGINE,
        /** Alíquotas informadas na requisição. */
        REQUEST,
        /** Alíquotas da tabela de premissas versionada em data/aliquotas/. */
        TABLE
    }

    public record RateAssumption(Tax tax, BigDecimal value, String source, String sourceUrl, LocalDate sourceDate,
                                 Status status) {
    }

    public record YearAssumptions(int year, List<RateAssumption> assumptions) {
        public Optional<RateAssumption> rate(Tax tax) {
            return assumptions.stream().filter(a -> a.tax() == tax).findFirst();
        }
    }

    /** Alíquotas que o usuário pode informar na requisição (todas opcionais individualmente). */
    public record RequestRates(BigDecimal cbs, BigDecimal ibsState, BigDecimal ibsMunicipal, BigDecimal isAdValorem,
                               BigDecimal isAdRem) {
        public boolean isEmpty() {
            return cbs == null && ibsState == null && ibsMunicipal == null && isAdValorem == null && isAdRem == null;
        }
    }

    /** Resultado da resolução: de onde vêm as alíquotas e quais são (vazio quando o motor resolve). */
    public record Resolution(Origin origin, List<RateAssumption> rates) {
        public Optional<RateAssumption> rate(Tax tax) {
            return rates.stream().filter(a -> a.tax() == tax).findFirst();
        }
    }
}
