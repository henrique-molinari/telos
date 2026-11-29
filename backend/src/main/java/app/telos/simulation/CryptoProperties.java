package app.telos.simulation;

import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param dataEncryptionKey            chave ativa (base64 de 32 bytes), variável TELOS_DATA_ENCRYPTION_KEY
 * @param dataEncryptionKeyId          identificador da chave ativa (vai no formato v2 do dado cifrado)
 * @param previousDataEncryptionKeys   chaves anteriores por id, só para ler dados antigos durante a rotação
 * @param reencryptOnStart             se verdadeiro, regrava na inicialização os dados que não usam a chave ativa
 */
@ConfigurationProperties("telos.security")
public record CryptoProperties(
        String dataEncryptionKey,
        @DefaultValue("k1") String dataEncryptionKeyId,
        @DefaultValue Map<String, String> previousDataEncryptionKeys,
        @DefaultValue("false") boolean reencryptOnStart) {
}
