package app.telos.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LogSafeTest {

    @Test
    void trocaQuebrasDeLinhaEControlePorUnderscore() {
        assertThat(LogSafe.clean("/api/v1/x\r\nFORJADO\tlinha\u0007")).isEqualTo("/api/v1/x__FORJADO_linha_");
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
