package app.telos.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LogSafeTest {

    @Test
    void substituiValorComQuebraDeLinhaOuControle() {
        assertThat(LogSafe.clean("/api/v1/x\r\nFORJADO")).isEqualTo("[caracteres invalidos]");
        assertThat(LogSafe.clean("/api/v1/x\u0007")).isEqualTo("[caracteres invalidos]");
        assertThat(LogSafe.clean("/api/v1/x y")).isEqualTo("[caracteres invalidos]");
    }

    @Test
    void mantemTextoNormal() {
        assertThat(LogSafe.clean("/api/v1/simulations")).isEqualTo("/api/v1/simulations");
    }

    @Test
    void nuloViraTraco() {
        assertThat(LogSafe.clean(null)).isEqualTo("-");
    }

    @Test
    void limitaOTamanho() {
        assertThat(LogSafe.clean("a".repeat(500))).hasSize(203).endsWith("...");
    }
}
