package app.telos.simulation;

import app.telos.simulation.SimulationModels.SimulationCommand;
import app.telos.simulation.SimulationModels.SimulationResult;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Histórico de simulações. SQL sempre parametrizado; colunas JSON criptografadas em repouso (FieldCipher), cada uma
 * amarrada à própria tabela, coluna e linha (AAD).
 */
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

    static String aad(String column, UUID id) {
        return "simulation|" + column + "|" + id;
    }

    public void save(SimulationCommand command, SimulationResult result) {
        UUID id = result.id();
        try {
            jdbc.sql("""
                    INSERT INTO simulation (id, created_at, engine_version, request_json, response_json,
                                            assumptions_json, simulated)
                    VALUES (:id, :createdAt, :engineVersion, :request, :response, :assumptions, :simulated)
                    """)
                    .param("id", id)
                    .param("createdAt", result.createdAt().atOffset(ZoneOffset.UTC))
                    .param("engineVersion", result.engine().version())
                    .param("request", cipher.encrypt(mapper.writeValueAsString(command), aad("request_json", id)))
                    .param("response", cipher.encrypt(mapper.writeValueAsString(result), aad("response_json", id)))
                    .param("assumptions",
                            cipher.encrypt(mapper.writeValueAsString(result.assumptions()), aad("assumptions_json", id)))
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
                        return mapper.readValue(cipher.decrypt(stored, aad("response_json", id)), SimulationResult.class);
                    } catch (JacksonException e) {
                        throw new IllegalStateException("Simulação armazenada em formato ilegível.", e);
                    }
                });
    }

    /** Apaga o histórico anterior ao limite de retenção. Devolve quantas linhas foram removidas. */
    public int deleteOlderThan(Instant cutoff) {
        return jdbc.sql("DELETE FROM simulation WHERE created_at < :cutoff")
                .param("cutoff", cutoff.atOffset(ZoneOffset.UTC))
                .update();
    }

    private record Stored(UUID id, String request, String response, String assumptions) {
    }

    /** Regrava com a chave ativa tudo o que ainda está em formato ou chave antigos. Devolve quantas linhas mudaram. */
    public int reencryptAll() {
        List<Stored> rows = jdbc.sql("SELECT id, request_json, response_json, assumptions_json FROM simulation "
                        + "WHERE request_json NOT LIKE :prefix OR response_json NOT LIKE :prefix "
                        + "OR assumptions_json NOT LIKE :prefix")
                .param("prefix", cipher.activePrefix() + "%")
                .query((rs, n) -> new Stored(rs.getObject("id", UUID.class), rs.getString("request_json"),
                        rs.getString("response_json"), rs.getString("assumptions_json")))
                .list();
        int changed = 0;
        for (Stored row : rows) {
            String request = rotate(row.request(), "request_json", row.id());
            String response = rotate(row.response(), "response_json", row.id());
            String assumptions = rotate(row.assumptions(), "assumptions_json", row.id());
            changed += jdbc.sql("UPDATE simulation SET request_json = :request, response_json = :response, "
                            + "assumptions_json = :assumptions WHERE id = :id")
                    .param("request", request).param("response", response).param("assumptions", assumptions)
                    .param("id", row.id()).update();
        }
        return changed;
    }

    private String rotate(String stored, String column, UUID id) {
        if (!cipher.needsRotation(stored)) {
            return stored;
        }
        return cipher.encrypt(cipher.decrypt(stored, aad(column, id)), aad(column, id));
    }
}
