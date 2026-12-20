package app.telos.simulation;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Apaga diariamente o histórico mais antigo que o prazo de retenção (telos.retention.days; 0 desliga a rotina). */
@Component
public class RetentionJob {

    private static final Logger log = LoggerFactory.getLogger(RetentionJob.class);

    private final SimulationRepository repository;
    private final int days;
    private final Clock clock = Clock.systemUTC();

    public RetentionJob(SimulationRepository repository, @Value("${telos.retention.days:90}") int days) {
        if (days < 0) {
            throw new IllegalStateException("telos.retention.days não pode ser negativo.");
        }
        this.repository = repository;
        this.days = days;
    }

    @Scheduled(cron = "${telos.retention.cron:0 30 3 * * *}")
    public void purge() {
        if (days == 0) {
            return;
        }
        int removed = repository.deleteOlderThan(Instant.now(clock).minus(Duration.ofDays(days)));
        log.info("Retenção: {} simulação(ões) anterior(es) a {} dias removida(s)", removed, days);
    }
}
