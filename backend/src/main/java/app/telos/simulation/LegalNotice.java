package app.telos.simulation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Component;

/**
 * Aviso legal curto, lido de docs/AVISO_LEGAL.md (copiado para o classpath no build) e preenchido a cada resultado.
 * O texto vive só em docs/AVISO_LEGAL.md: não há cópia no código.
 */
@Component
public class LegalNotice {

    private static final String RESOURCE = "/legal/AVISO_LEGAL.md";
    private static final String HEADING = "## Versão curta";
    private static final DateTimeFormatter BR_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.of("pt", "BR"));

    private final String template;

    public LegalNotice() {
        this.template = loadShortTemplate();
    }

    /** @param referenceDate data de referência da legislação; null vira "A VERIFICAR" */
    public String fill(String engineVersion, LocalDate referenceDate) {
        String date = referenceDate == null ? "A VERIFICAR" : BR_DATE.format(referenceDate);
        return template.replace("{versão do motor}", engineVersion).replace("{data}", date);
    }

    static String extractShortTemplate(String markdown) {
        String[] lines = markdown.split("\\R");
        boolean inSection = false;
        for (String line : lines) {
            if (!inSection) {
                inSection = line.trim().startsWith(HEADING);
            } else if (!line.isBlank()) {
                return line.trim();
            }
        }
        throw new IllegalStateException("Versão curta do aviso legal não encontrada em docs/AVISO_LEGAL.md.");
    }

    private static String loadShortTemplate() {
        try (InputStream in = LegalNotice.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("docs/AVISO_LEGAL.md não está no classpath (" + RESOURCE + ").");
            }
            return extractShortTemplate(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException("Falha ao ler o aviso legal.", e);
        }
    }
}
