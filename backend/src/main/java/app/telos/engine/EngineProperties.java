package app.telos.engine;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("telos.engine")
public record EngineProperties(String baseUrl, Duration connectTimeout, Duration readTimeout, Duration metadataCacheTtl) {
}
