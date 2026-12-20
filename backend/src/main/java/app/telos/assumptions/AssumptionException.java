package app.telos.assumptions;

/** Erros de premissas de alíquotas; cada um vira um erro claro da API, sem chamar o motor. */
public abstract class AssumptionException extends RuntimeException {

    private final String code;

    protected AssumptionException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }

    /** Ano sem alíquotas na tabela e sem alíquotas informadas: a Telos não chuta valores (ADR-0003). */
    public static class Missing extends AssumptionException {
        private final int year;

        public Missing(int year) {
            super("PREMISSA_AUSENTE", "Não há alíquotas cadastradas para " + year
                    + ". Informe as alíquotas (CBS, IBS estadual e IBS municipal) na simulação; a Telos não estima valores sem fonte oficial.");
            this.year = year;
        }

        public int year() {
            return year;
        }
    }

    /** Antes do ano de corte o motor proíbe alíquotas informadas (REG-036). */
    public static class NotAllowed extends AssumptionException {
        public NotAllowed(int year) {
            super("ALIQUOTAS_NAO_PERMITIDAS", "Para fatos geradores em " + year
                    + " o motor usa as alíquotas de referência dele e não aceita alíquotas informadas. Remova as alíquotas da simulação.");
        }
    }

    /** O motor exige as três alíquotas juntas (REG-037). */
    public static class Incomplete extends AssumptionException {
        public Incomplete() {
            super("ALIQUOTAS_INCOMPLETAS",
                    "Informe as três alíquotas juntas: CBS, IBS estadual e IBS municipal.");
        }
    }

    /** Arquivo de premissas inválido: a aplicação não inicia. */
    public static class InvalidFile extends IllegalStateException {
        public InvalidFile(String file, String problem) {
            super("Premissas de alíquotas inválidas em " + file + ": " + problem);
        }
    }
}
