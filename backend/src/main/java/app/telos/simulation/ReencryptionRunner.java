package app.telos.simulation;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Na inicialização, se telos.security.reencrypt-on-start=true, regrava o histórico com a chave ativa (rotação). */
@Component
public class ReencryptionRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ReencryptionRunner.class);

    private final SimulationRepository repository;
    private final boolean enabled;

    public ReencryptionRunner(SimulationRepository repository, CryptoProperties props) {
        this.repository = repository;
        this.enabled = props.reencryptOnStart();
    }

    @Override
    public void run(ApplicationArguments args) {
        if (enabled) {
            log.info("Rotação de chave: {} simulação(ões) regravada(s) com a chave ativa", repository.reencryptAll());
        }
    }
}
