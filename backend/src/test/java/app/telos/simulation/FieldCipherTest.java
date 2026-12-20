package app.telos.simulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class FieldCipherTest {

    // Chaves sintéticas de teste (32 bytes), sem uso fora dos testes.
    private static final String KEY = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    private static final String OTHER = Base64.getEncoder().encodeToString("ffffffffffffffffffffffffffffffff".getBytes());
    private static final String AAD = "simulation|response_json|00000000-0000-0000-0000-000000000001";

    @Test
    void roundTripAndRandomIv() {
        FieldCipher c = new FieldCipher(KEY);
        String a = c.encrypt("{\"amount\":\"1000.00\"}", AAD);
        String b = c.encrypt("{\"amount\":\"1000.00\"}", AAD);
        assertThat(a).startsWith("v2:k1:").doesNotContain("1000").isNotEqualTo(b);
        assertThat(c.decrypt(a, AAD)).isEqualTo("{\"amount\":\"1000.00\"}");
    }

    @Test
    void wrongKeyOrTamperingFails() {
        String enc = new FieldCipher(KEY).encrypt("segredo", AAD);
        assertThatThrownBy(() -> new FieldCipher(OTHER).decrypt(enc, AAD)).isInstanceOf(IllegalStateException.class);
        String tampered = enc.substring(0, enc.length() - 4) + (enc.endsWith("AAAA") ? "BBBB" : "AAAA");
        assertThatThrownBy(() -> new FieldCipher(KEY).decrypt(tampered, AAD)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new FieldCipher(KEY).decrypt("texto puro", AAD)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void blobMovedToAnotherRowOrColumnDoesNotDecrypt() {
        FieldCipher c = new FieldCipher(KEY);
        String enc = c.encrypt("segredo", AAD);
        assertThatThrownBy(() -> c.decrypt(enc, "simulation|response_json|00000000-0000-0000-0000-000000000002"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> c.decrypt(enc, "simulation|request_json|00000000-0000-0000-0000-000000000001"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void invalidKeysAreRejectedWithoutPrintingThem() {
        assertThatThrownBy(() -> new FieldCipher("")).hasMessageContaining("32 bytes");
        assertThatThrownBy(() -> new FieldCipher("curta")).isInstanceOf(IllegalStateException.class);
        String shortKey = Base64.getEncoder().encodeToString("curta".getBytes());
        assertThatThrownBy(() -> new FieldCipher(shortKey)).message().doesNotContain(shortKey);
        assertThatThrownBy(() -> new FieldCipher("id inválido!", KEY, Map.of())).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rotationKeepsOldDataReadableAndFlagsItForRegravation() {
        String old = new FieldCipher("k1", KEY, Map.of()).encrypt("dado", AAD);
        FieldCipher rotated = new FieldCipher("k2", OTHER, Map.of("k1", KEY));
        assertThat(rotated.decrypt(old, AAD)).isEqualTo("dado");
        assertThat(rotated.needsRotation(old)).isTrue();
        String fresh = rotated.encrypt("dado", AAD);
        assertThat(fresh).startsWith("v2:k2:");
        assertThat(rotated.needsRotation(fresh)).isFalse();
        assertThatThrownBy(() -> new FieldCipher("k2", OTHER, Map.of()).decrypt(old, AAD))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("não está configurada");
    }

    @Test
    void legacyV1ValuesStillDecryptAndAreFlaggedForRotation() throws Exception {
        byte[] iv = new byte[12];
        new SecureRandom().nextBytes(iv);
        Cipher legacy = Cipher.getInstance("AES/GCM/NoPadding");
        legacy.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(Base64.getDecoder().decode(KEY), "AES"),
                new GCMParameterSpec(128, iv));
        byte[] enc = legacy.doFinal("antigo".getBytes(StandardCharsets.UTF_8));
        byte[] all = new byte[iv.length + enc.length];
        System.arraycopy(iv, 0, all, 0, iv.length);
        System.arraycopy(enc, 0, all, iv.length, enc.length);
        String v1 = "v1:" + Base64.getEncoder().encodeToString(all);

        FieldCipher c = new FieldCipher(KEY);
        assertThat(c.decrypt(v1, AAD)).isEqualTo("antigo");
        assertThat(c.needsRotation(v1)).isTrue();
    }
}
