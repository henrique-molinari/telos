package app.telos.simulation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import org.junit.jupiter.api.Test;

class FieldCipherTest {

    // Chave sintética de teste (32 bytes), sem uso fora dos testes.
    private static final String KEY = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
    private static final String OTHER = Base64.getEncoder().encodeToString("ffffffffffffffffffffffffffffffff".getBytes());

    @Test
    void roundTripAndRandomIv() {
        FieldCipher c = new FieldCipher(KEY);
        String a = c.encrypt("{\"amount\":\"1000.00\"}");
        String b = c.encrypt("{\"amount\":\"1000.00\"}");
        assertThat(a).startsWith("v1:").doesNotContain("1000").isNotEqualTo(b);
        assertThat(c.decrypt(a)).isEqualTo("{\"amount\":\"1000.00\"}");
    }

    @Test
    void wrongKeyOrTamperingFails() {
        String enc = new FieldCipher(KEY).encrypt("segredo");
        assertThatThrownBy(() -> new FieldCipher(OTHER).decrypt(enc)).isInstanceOf(IllegalStateException.class);
        String tampered = enc.substring(0, enc.length() - 4) + (enc.endsWith("AAAA") ? "BBBB" : "AAAA");
        assertThatThrownBy(() -> new FieldCipher(KEY).decrypt(tampered)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new FieldCipher(KEY).decrypt("texto puro")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void invalidKeysAreRejectedWithoutPrintingThem() {
        assertThatThrownBy(() -> new FieldCipher("")).hasMessageContaining("32 bytes");
        assertThatThrownBy(() -> new FieldCipher("curta")).isInstanceOf(IllegalStateException.class);
        String shortKey = Base64.getEncoder().encodeToString("curta".getBytes());
        assertThatThrownBy(() -> new FieldCipher(shortKey)).message().doesNotContain(shortKey);
    }
}
