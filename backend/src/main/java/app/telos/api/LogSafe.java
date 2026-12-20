package app.telos.api;

/** Neutraliza valores vindos do cliente antes de irem para o log (evita forjar linhas de log). */
final class LogSafe {

    private static final int MAX = 200;

    private LogSafe() {
    }

    /** Troca quebras de linha e demais caracteres de controle por "_" e limita o tamanho. */
    static String clean(String value) {
        if (value == null) {
            return "-";
        }
        String s = value.replaceAll("[\\r\\n]", "_").replaceAll("\\p{Cntrl}", "_");
        return s.length() > MAX ? s.substring(0, MAX) + "..." : s;
    }
}
