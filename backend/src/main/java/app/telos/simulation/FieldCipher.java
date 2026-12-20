package app.telos.simulation;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Criptografia em repouso (AES-256-GCM) das colunas JSON do histórico (dados de empresas são sensíveis; ver ADR-0005
 * e ADR-0007).
 *
 * <p>Formato atual: {@code v2:<idDaChave>:base64(iv de 12 bytes + texto cifrado com tag)}. O contexto autenticado
 * (AAD) é passado pelo chamador (tabela, coluna e id da linha), então um blob copiado para outra linha ou coluna
 * deixa de decifrar. O formato antigo {@code v1:} (sem id de chave e sem AAD) continua legível, para migração.
 *
 * <p>Rotação: configure a chave nova como ativa (com um novo id) e mova a antiga para as chaves anteriores; a leitura
 * continua funcionando e a regravação (ver SimulationRepository#reencryptAll) migra os dados. Nenhuma chave é impressa.
 */
@Component
public class FieldCipher {

    private static final String PREFIX_V1 = "v1:";
    private static final String PREFIX_V2 = "v2:";
    private static final Pattern KEY_ID = Pattern.compile("[A-Za-z0-9_-]{1,16}");
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final String activeId;
    private final Map<String, SecretKeySpec> keys = new LinkedHashMap<>();
    private final SecureRandom random = new SecureRandom();

    /** Uma só chave, com id padrão "k1" (testes e uso simples). */
    public FieldCipher(String base64Key) {
        this("k1", base64Key, Map.of());
    }

    @Autowired
    public FieldCipher(CryptoProperties props) {
        this(props.dataEncryptionKeyId(), props.dataEncryptionKey(), props.previousDataEncryptionKeys());
    }

    public FieldCipher(String activeId, String activeBase64Key, Map<String, String> previous) {
        if (activeId == null || !KEY_ID.matcher(activeId).matches()) {
            throw new IllegalStateException("O id da chave de criptografia deve ter de 1 a 16 caracteres [A-Za-z0-9_-].");
        }
        this.activeId = activeId;
        keys.put(activeId, parse("TELOS_DATA_ENCRYPTION_KEY", activeBase64Key));
        if (previous != null) {
            previous.forEach((id, value) -> {
                if (!KEY_ID.matcher(id).matches() || keys.containsKey(id)) {
                    throw new IllegalStateException("Id de chave anterior inválido ou repetido.");
                }
                keys.put(id, parse("chave anterior de criptografia", value));
            });
        }
    }

    private static SecretKeySpec parse(String name, String base64) {
        byte[] raw;
        try {
            raw = Base64.getDecoder().decode(base64 == null ? "" : base64.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(name + " não é base64 válido.");
        }
        if (raw.length != 32) {
            throw new IllegalStateException(
                    name + " deve ser uma chave de 32 bytes em base64 (gere com: openssl rand -base64 32).");
        }
        return new SecretKeySpec(raw, "AES");
    }

    /** Cifra com a chave ativa, amarrando o texto ao contexto {@code aad}. */
    public String encrypt(String plain, String aad) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, keys.get(activeId), new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(aad.getBytes(StandardCharsets.UTF_8));
            byte[] enc = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] out = new byte[Math.addExact(iv.length, enc.length)];
            System.arraycopy(iv, 0, out, 0, iv.length);
            System.arraycopy(enc, 0, out, iv.length, enc.length);
            return PREFIX_V2 + activeId + ":" + Base64.getEncoder().encodeToString(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Falha ao criptografar dado em repouso.", e);
        }
    }

    public String decrypt(String stored, String aad) {
        if (stored == null) {
            throw new IllegalStateException("Dado em repouso em formato desconhecido.");
        }
        try {
            if (stored.startsWith(PREFIX_V2)) {
                int sep = stored.indexOf(':', PREFIX_V2.length());
                if (sep < 0) {
                    throw new IllegalStateException("Dado em repouso em formato desconhecido.");
                }
                SecretKeySpec key = keys.get(stored.substring(PREFIX_V2.length(), sep));
                if (key == null) {
                    throw new IllegalStateException("Dado em repouso cifrado com uma chave que não está configurada.");
                }
                return open(key, Base64.getDecoder().decode(stored.substring(sep + 1)), aad.getBytes(StandardCharsets.UTF_8));
            }
            if (stored.startsWith(PREFIX_V1)) {
                byte[] all = Base64.getDecoder().decode(stored.substring(PREFIX_V1.length()));
                for (SecretKeySpec key : keys.values()) {
                    try {
                        return open(key, all, null);
                    } catch (GeneralSecurityException ignored) {
                        // tenta a próxima chave configurada (o formato v1 não guarda o id da chave)
                    }
                }
            }
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            // cai na mensagem genérica abaixo, sem detalhes do dado
        }
        throw new IllegalStateException("Falha ao descriptografar dado em repouso (chave incorreta ou dado corrompido).");
    }

    /** Prefixo do formato atual com a chave ativa (usado para achar dados que precisam de regravação). */
    public String activePrefix() {
        return PREFIX_V2 + activeId + ":";
    }

    /** Verdadeiro se o valor não está no formato atual com a chave ativa (candidato à regravação). */
    public boolean needsRotation(String stored) {
        return stored == null || !stored.startsWith(activePrefix());
    }

    private static String open(SecretKeySpec key, byte[] all, byte[] aad) throws GeneralSecurityException {
        if (all.length <= IV_BYTES) {
            throw new IllegalArgumentException("dado curto demais");
        }
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, all, 0, IV_BYTES));
        if (aad != null) {
            cipher.updateAAD(aad);
        }
        return new String(cipher.doFinal(all, IV_BYTES, all.length - IV_BYTES), StandardCharsets.UTF_8);
    }
}
