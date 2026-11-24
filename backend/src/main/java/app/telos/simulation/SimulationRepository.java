package app.telos.simulation;

import app.telos.simulation.SimulationModels.SimulationCommand;
import app.telos.simulation.SimulationModels.SimulationResult;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Histórico de simulações. SQL sempre parametrizado; colunas JSON criptografadas em repouso (FieldCipher). */
@Repository
public class SimulationRepository {

    private final JdbcClient jdbc;
    private final JsonMapper mapper;
    private final FieldCipher cipher;

    public SimulationRepository(JdbcClient jdbc, JsonMapper mapper, FieldCipher cipher) {
        this.jdbc = jdbc;
        this.mapper = mapper;
        this.cipher = cipher;
    }

    public void save(SimulationCommand command, SimulationResult result) {
        try {
            jdbc.sql("""
                    INSERT INTO simulation (id, created_at, engine_version, request_json, response_json,
                                            assumptions_json, simulated)
                    VALUES (:id, :createdAt, :engineVersion, :request, :response, :assumptions, :simulated)
                    """)
                    .param("id", result.id())
                    .param("createdAt", result.createdAt().atOffset(ZoneOffset.UTC))
                    .param("engineVersion", result.engine().version())
                    .param("request", cipher.encrypt(mapper.writeValueAsString(command)))
                    .param("response", cipher.encrypt(mapper.writeValueAsString(result)))
                    .param("assumptions", cipher.encrypt(mapper.writeValueAsString(result.assumptions())))
                    .param("simulated", result.simulated())
                    .update();
        } catch (JacksonException e) {
            throw new IllegalStateException("Falha ao serializar a simulação para o histórico.", e);
        }
    }

    public Optional<SimulationResult> find(UUID id) {
        return jdbc.sql("SELECT response_json FROM simulation WHERE id = :id")
                .param("id", id)
                .query(String.class)
                .optional()
                .map(stored -> {
                    try {
                        return mapper.readValue(cipher.decrypt(stored), SimulationResult.class);
                    } catch (JacksonException e) {
                        throw new IllegalStateException("Simulação armazenada em formato ilegível.", e);
                    }
                });
    }
}
