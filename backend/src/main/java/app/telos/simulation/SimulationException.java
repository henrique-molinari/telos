package app.telos.simulation;

import app.telos.simulation.SimulationModels.ResultError;
import java.util.List;

/** Falhas do caso de uso de simulação que não são do motor nem de premissas. */
public class SimulationException extends RuntimeException {

    private final String code;
    private final List<ResultError> errors;

    public SimulationException(String code, String message, List<ResultError> errors) {
        super(message);
        this.code = code;
        this.errors = errors == null ? List.of() : List.copyOf(errors);
    }

    public String code() {
        return code;
    }

    public List<ResultError> errors() {
        return errors;
    }
}
