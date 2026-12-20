package app.telos.api;

/** Neutraliza valores vindos do cliente antes de irem para o log (evita forjar linhas de log). */
final class LogSafe {

    private static final int MAX = 200;
    private static final String INVALIDO = "[caracteres invalidos]";

    private LogSafe() {
    }

    /**
     * Devolve o valor só se tiver apenas caracteres comuns de método e caminho HTTP (lista de permitidos);
     * qualquer outro caractere, inclusive controles e quebras de linha, troca o valor inteiro por um texto fixo.
     */
    static String clean(String value) {
        if (value == null) {
            return "-";
        }
        String s = value.length() > MAX ? value.substring(0, MAX) : value;
        if (s.matches("[A-Za-z0-9/._~%:;,=@+-]*")) {
            return value.length() > MAX ? s + "..." : s;
        }
        return INVALIDO;
    }
}
