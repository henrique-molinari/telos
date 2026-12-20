package app.telos.api;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param apiToken        chave de acesso à API (variável TELOS_API_TOKEN); vazia = acesso sem chave (só desenvolvimento local)
 * @param requireApiToken se verdadeiro, a aplicação não inicia sem uma chave válida (perfil prod)
 * @param readPerMinute   requisições de leitura por minuto e por endereço
 * @param writePerMinute  requisições de escrita (POST) por minuto e por endereço
 */
@ConfigurationProperties("telos.security")
public record ApiSecurityProperties(
        String apiToken,
        @DefaultValue("false") boolean requireApiToken,
        @DefaultValue("240") int readPerMinute,
        @DefaultValue("30") int writePerMinute) {
}
