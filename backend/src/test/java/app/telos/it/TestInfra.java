package app.telos.it;

import com.github.dockerjava.api.exception.NotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.testcontainers.DockerClientFactory;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * Infraestrutura real dos testes de integração: PostgreSQL e o motor oficial em contêiner (sem simular nenhum dos dois).
 * Singleton por JVM. A imagem do motor é a {@code telos-engine:1.7.2} se já existir localmente (por exemplo depois de
 * "docker compose build engine"); caso contrário é construída de engine/Dockerfile (demora alguns minutos na primeira vez).
 * Para usar outra imagem: variável de ambiente TELOS_ENGINE_IMAGE.
 */
final class TestInfra {

    static final String DEFAULT_ENGINE_IMAGE = "telos-engine:1.7.2";

    /** Senha SINTÉTICA do papel telos_app, só para os testes. */
    static final String APP_PASSWORD = "tst" + java.util.UUID.randomUUID().toString().replace("-", "");

    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");
    static final GenericContainer<?> ENGINE = newEngine();

    /** Premissas SINTÉTICAS (ano 2030 fictício), só para teste; não são alíquotas oficiais. */
    static final Path ASSUMPTIONS_DIR = createAssumptionsDir();

    static {
        POSTGRES.start();
        ENGINE.start();
    }

    private TestInfra() {
    }

    static String engineBaseUrl() {
        return "http://" + ENGINE.getHost() + ":" + ENGINE.getMappedPort(8080) + "/api/calculadora";
    }

    private static GenericContainer<?> newEngine() {
        String override = System.getenv("TELOS_ENGINE_IMAGE");
        String name = override != null && !override.isBlank() ? override : DEFAULT_ENGINE_IMAGE;
        GenericContainer<?> container;
        if (existsLocally(name)) {
            container = new GenericContainer<>(DockerImageName.parse(name));
        } else {
            Path dockerfile = Path.of("..", "engine", "Dockerfile").toAbsolutePath().normalize();
            if (!Files.isRegularFile(dockerfile)) {
                throw new IllegalStateException("Imagem " + name + " não encontrada e " + dockerfile + " não existe.");
            }
            container = new GenericContainer<>(new ImageFromDockerfile("telos-engine-it", false)
                    .withFileFromPath("Dockerfile", dockerfile));
        }
        return container.withExposedPorts(8080).waitingFor(Wait.forHealthcheck().withStartupTimeout(Duration.ofMinutes(5)));
    }

    private static boolean existsLocally(String image) {
        try {
            DockerClientFactory.instance().client().inspectImageCmd(image).exec();
            return true;
        } catch (NotFoundException e) {
            return false;
        }
    }

    private static Path createAssumptionsDir() {
        try {
            Path dir = Files.createTempDirectory("telos-assumptions-it");
            Files.writeString(dir.resolve("2030.json"), """
                    {"year":2030,"assumptions":[
                     {"tax":"CBS","value":"1.5","source":"SINTÉTICO de teste (não é alíquota oficial)","sourceDate":"2026-11-01","status":"premissa"},
                     {"tax":"IBS_STATE","value":"2.5","source":"SINTÉTICO de teste (não é alíquota oficial)","sourceDate":"2026-11-01","status":"premissa"},
                     {"tax":"IBS_MUNICIPAL","value":"0.5","source":"SINTÉTICO de teste (não é alíquota oficial)","sourceDate":"2026-11-01","status":"premissa"}]}
                    """);
            return dir;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
