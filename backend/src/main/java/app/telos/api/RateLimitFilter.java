package app.telos.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Limite de requisições por endereço e por minuto (janela fixa, em memória). Escritas (POST) têm limite próprio,
 * menor que o das leituras. Atrás de um proxy reverso, configure o encaminhamento do endereço do cliente no
 * servidor (server.forward-headers-strategy) para que o limite não se aplique ao proxy inteiro.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);
    private static final long WINDOW_MS = 60_000L;
    private static final int MAX_TRACKED = 10_000;

    private record Window(long startMs, int count) {
    }

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int readLimit;
    private final int writeLimit;
    private final Clock clock;

    @Autowired
    public RateLimitFilter(ApiSecurityProperties props) {
        this(props, Clock.systemUTC());
    }

    RateLimitFilter(ApiSecurityProperties props, Clock clock) {
        this.readLimit = props.readPerMinute();
        this.writeLimit = props.writePerMinute();
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return !path.startsWith("/api/") || path.equals("/api/v1/health");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean write = "POST".equals(request.getMethod());
        int limit = write ? writeLimit : readLimit;
        String key = (write ? "W|" : "R|") + request.getRemoteAddr();
        long now = clock.millis();
        if (windows.size() > MAX_TRACKED) {
            windows.entrySet().removeIf(e -> now - e.getValue().startMs() >= WINDOW_MS);
            if (windows.size() > MAX_TRACKED) {
                windows.clear();
            }
        }
        Window w = windows.compute(key, (k, old) ->
                old == null || now - old.startMs() >= WINDOW_MS ? new Window(now, 1) : new Window(old.startMs(), old.count() + 1));
        if (w.count() > limit) {
            long retry = Math.max(1, (w.startMs() + WINDOW_MS - now + 999) / 1000);
            response.setHeader("Retry-After", Long.toString(retry));
            log.warn("Limite de requisições excedido em {} {}", LogSafe.clean(request.getMethod()), LogSafe.clean(request.getRequestURI()));
            ProblemResponses.write(response, 429, "LIMITE_EXCEDIDO", "Muitas requisições",
                    "Limite de requisições excedido. Tente novamente em instantes.");
            return;
        }
        chain.doFilter(request, response);
    }
}
