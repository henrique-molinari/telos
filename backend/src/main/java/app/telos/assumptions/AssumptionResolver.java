package app.telos.assumptions;

import app.telos.assumptions.AssumptionException.Incomplete;
import app.telos.assumptions.AssumptionException.Missing;
import app.telos.assumptions.AssumptionException.NotAllowed;
import app.telos.assumptions.AssumptionModels.Origin;
import app.telos.assumptions.AssumptionModels.RateAssumption;
import app.telos.assumptions.AssumptionModels.RequestRates;
import app.telos.assumptions.AssumptionModels.Resolution;
import app.telos.assumptions.AssumptionModels.Status;
import app.telos.assumptions.AssumptionModels.Tax;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Decide de onde vêm as alíquotas de uma simulação, antes de qualquer chamada ao motor (ADR-0003):
 * até o ano de corte, o motor; depois, a requisição ou a tabela; sem nenhuma das duas, PREMISSA_AUSENTE.
 */
@Service
public class AssumptionResolver {

    public static final String REQUEST_SOURCE = "Informada pelo usuário na simulação";

    private final AssumptionCatalog catalog;

    public AssumptionResolver(AssumptionCatalog catalog) {
        this.catalog = catalog;
    }

    public Resolution resolve(int year, RequestRates requested) {
        boolean engineYear = year <= catalog.engineResolvedUntilYear();
        if (engineYear) {
            if (requested != null && !requested.isEmpty()) {
                throw new NotAllowed(year);
            }
            return new Resolution(Origin.ENGINE, List.of());
        }
        if (requested != null && !requested.isEmpty()) {
            return fromRequest(requested);
        }
        var table = catalog.forYear(year).orElseThrow(() -> new Missing(year));
        return new Resolution(Origin.TABLE, table.assumptions());
    }

    private static Resolution fromRequest(RequestRates r) {
        if (r.cbs() == null || r.ibsState() == null || r.ibsMunicipal() == null) {
            throw new Incomplete();
        }
        List<RateAssumption> list = new ArrayList<>();
        list.add(requestRate(Tax.CBS, r.cbs()));
        list.add(requestRate(Tax.IBS_STATE, r.ibsState()));
        list.add(requestRate(Tax.IBS_MUNICIPAL, r.ibsMunicipal()));
        if (r.isAdValorem() != null) {
            list.add(requestRate(Tax.IS_AD_VALOREM, r.isAdValorem()));
        }
        if (r.isAdRem() != null) {
            list.add(requestRate(Tax.IS_AD_REM, r.isAdRem()));
        }
        return new Resolution(Origin.REQUEST, List.copyOf(list));
    }

    private static RateAssumption requestRate(Tax tax, BigDecimal value) {
        return new RateAssumption(tax, value, REQUEST_SOURCE, null, null, Status.premissa);
    }
}
