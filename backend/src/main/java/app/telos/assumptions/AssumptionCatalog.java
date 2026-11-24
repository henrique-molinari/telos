package app.telos.assumptions;

import app.telos.assumptions.AssumptionException.InvalidFile;
import app.telos.assumptions.AssumptionModels.RateAssumption;
import app.telos.assumptions.AssumptionModels.Status;
import app.telos.assumptions.AssumptionModels.Tax;
import app.telos.assumptions.AssumptionModels.YearAssumptions;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Carrega e valida, na inicialização, os arquivos {@code {ano}.json} de data/aliquotas/ (ADR-0003).
 * Qualquer inconsistência impede a aplicação de iniciar: erro silencioso em cálculo tributário é pior que falhar.
 */
@Component
public class AssumptionCatalog {

    private static final Logger log = LoggerFactory.getLogger(AssumptionCatalog.class);
    private static final Pattern FILE_NAME = Pattern.compile("(\\d{4})\\.json");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final int engineResolvedUntilYear;
    private final TreeMap<Integer, YearAssumptions> years = new TreeMap<>();

    @Autowired
    public AssumptionCatalog(AssumptionProperties props, JsonMapper mapper) {
        this(props, mapper, Clock.systemDefaultZone());
    }

    public AssumptionCatalog(AssumptionProperties props, JsonMapper mapper, Clock clock) {
        this.engineResolvedUntilYear = props.engineResolvedUntilYear();
        // campos desconhecidos nos arquivos de premissas (erro de digitação) devem impedir a inicialização
        JsonMapper strict = mapper.rebuild().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
        Path dir = Path.of(props.directory()).toAbsolutePath().normalize();
        if (!Files.isDirectory(dir)) {
            throw new InvalidFile(dir.toString(), "a pasta de premissas não existe (configure telos.assumptions.directory)");
        }
        List<Path> files;
        try (Stream<Path> s = Files.list(dir)) {
            files = s.filter(p -> p.getFileName().toString().endsWith(".json")).sorted().toList();
        } catch (IOException e) {
            throw new InvalidFile(dir.toString(), "não foi possível listar a pasta: " + e.getMessage());
        }
        for (Path file : files) {
            YearAssumptions loaded = load(file, strict, LocalDate.now(clock));
            years.put(loaded.year(), loaded);
        }
        log.info("Premissas de alíquotas carregadas: anos {}", years.keySet());
    }

    public Optional<YearAssumptions> forYear(int year) {
        return Optional.ofNullable(years.get(year));
    }

    public List<Integer> years() {
        return List.copyOf(years.keySet());
    }

    public int engineResolvedUntilYear() {
        return engineResolvedUntilYear;
    }

    /** Data da fonte mais recente entre todas as premissas carregadas (usada como data de referência alternativa). */
    public Optional<LocalDate> latestSourceDate() {
        return years.values().stream().flatMap(y -> y.assumptions().stream()).map(RateAssumption::sourceDate)
                .max(LocalDate::compareTo);
    }

    // ---- arquivo ----

    record RawFile(Integer year, List<RawRate> assumptions) {
    }

    record RawRate(String tax, String value, String source, String sourceUrl, String sourceDate, String status) {
    }

    private YearAssumptions load(Path file, JsonMapper mapper, LocalDate today) {
        String name = file.getFileName().toString();
        var matcher = FILE_NAME.matcher(name);
        if (!matcher.matches()) {
            throw new InvalidFile(name, "o nome do arquivo deve ser {ano}.json (por exemplo 2028.json)");
        }
        int yearFromName = Integer.parseInt(matcher.group(1));
        RawFile raw;
        try {
            raw = mapper.readValue(Files.readString(file, StandardCharsets.UTF_8), RawFile.class);
        } catch (JacksonException | IOException e) {
            throw new InvalidFile(name, "JSON ilegível ou com campo desconhecido (" + e.getClass().getSimpleName() + ")");
        }
        if (raw == null || raw.year() == null) {
            throw new InvalidFile(name, "campo 'year' ausente");
        }
        if (raw.year() != yearFromName) {
            throw new InvalidFile(name, "o ano do conteúdo (" + raw.year() + ") difere do ano do nome do arquivo");
        }
        if (raw.year() <= engineResolvedUntilYear) {
            throw new InvalidFile(name, "até " + engineResolvedUntilYear
                    + " as alíquotas vêm do motor; a tabela só aceita anos posteriores");
        }
        if (raw.assumptions() == null || raw.assumptions().isEmpty()) {
            throw new InvalidFile(name, "lista 'assumptions' ausente ou vazia");
        }
        List<RateAssumption> rates = new ArrayList<>();
        Set<Tax> seen = new HashSet<>();
        for (RawRate r : raw.assumptions()) {
            RateAssumption rate = parseRate(name, r, today);
            if (!seen.add(rate.tax())) {
                throw new InvalidFile(name, "tributo repetido: " + rate.tax());
            }
            rates.add(rate);
        }
        Set<Tax> missing = EnumSet.noneOf(Tax.class);
        for (Tax t : Tax.values()) {
            if (t.requiredByEngine() && !seen.contains(t)) {
                missing.add(t);
            }
        }
        if (!missing.isEmpty()) {
            throw new InvalidFile(name, "faltam tributos obrigatórios: " + missing
                    + " (o motor exige CBS, IBS estadual e IBS municipal juntos; se não há fonte oficial, não crie o arquivo do ano)");
        }
        return new YearAssumptions(raw.year(), List.copyOf(rates));
    }

    private RateAssumption parseRate(String file, RawRate r, LocalDate today) {
        if (r == null) {
            throw new InvalidFile(file, "item nulo em 'assumptions'");
        }
        Tax tax;
        try {
            tax = Tax.valueOf(String.valueOf(r.tax()));
        } catch (IllegalArgumentException e) {
            throw new InvalidFile(file, "tributo inválido '" + r.tax() + "' (use " + List.of(Tax.values()) + ")");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(String.valueOf(r.value()).trim());
        } catch (NumberFormatException e) {
            throw new InvalidFile(file, tax + ": valor '" + r.value() + "' não é um decimal (use string, ex.: \"8.8\")");
        }
        if (value.signum() < 0 || value.compareTo(HUNDRED) > 0) {
            throw new InvalidFile(file, tax + ": valor fora do intervalo 0 a 100");
        }
        if (isBlank(r.source())) {
            throw new InvalidFile(file, tax + ": 'source' (fonte oficial) é obrigatória");
        }
        LocalDate sourceDate;
        try {
            sourceDate = LocalDate.parse(String.valueOf(r.sourceDate()));
        } catch (DateTimeParseException e) {
            throw new InvalidFile(file, tax + ": 'sourceDate' deve estar no formato AAAA-MM-DD");
        }
        if (sourceDate.isAfter(today)) {
            throw new InvalidFile(file, tax + ": 'sourceDate' está no futuro");
        }
        if (r.sourceUrl() != null && !r.sourceUrl().startsWith("https://")) {
            throw new InvalidFile(file, tax + ": 'sourceUrl' deve começar com https://");
        }
        Status status;
        try {
            status = Status.valueOf(String.valueOf(r.status()));
        } catch (IllegalArgumentException e) {
            throw new InvalidFile(file, tax + ": 'status' deve ser definitiva ou premissa");
        }
        return new RateAssumption(tax, value, r.source().trim(), r.sourceUrl(), sourceDate, status);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
