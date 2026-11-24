package app.telos.api;

import app.telos.simulation.SimulationModels.SimulationResult;
import app.telos.simulation.SimulationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/simulations")
@Tag(name = "Simulações")
public class SimulationController {

    private final SimulationService service;

    public SimulationController(SimulationService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Simula CBS, IBS e IS de um item pelo motor oficial da Receita",
            description = "Estimativa, não parecer. De 2027 em diante o resultado é sempre uma simulação.")
    public ResponseEntity<SimulationResult> create(@Valid @RequestBody SimulationRequest request) {
        SimulationResult result = service.simulate(request.toCommand());
        return ResponseEntity.created(URI.create("/api/v1/simulations/" + result.id())).body(result);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta uma simulação do histórico")
    public ResponseEntity<?> get(@PathVariable UUID id) {
        return service.find(id).<ResponseEntity<?>>map(ResponseEntity::ok).orElseGet(() -> {
            ProblemDetail pd = ApiExceptionHandler.problem(HttpStatus.NOT_FOUND, "SIMULACAO_NAO_ENCONTRADA",
                    "Simulação não encontrada", "Não existe simulação com esse identificador.");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(pd);
        });
    }
}
