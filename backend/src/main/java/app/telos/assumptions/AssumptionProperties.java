package app.telos.assumptions;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param directory               pasta com os arquivos {ano}.json (data/aliquotas/)
 * @param engineResolvedUntilYear último ano (inclusive) em que o motor resolve as alíquotas sozinho
 */
@ConfigurationProperties("telos.assumptions")
public record AssumptionProperties(String directory, int engineResolvedUntilYear) {
}
