package app.telos.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Limite de tamanho do corpo e cabeçalhos de segurança básicos (P14). CORS permanece fechado (mesma origem). */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebHardeningFilter extends OncePerRequestFilter {

    static final long MAX_BODY_BYTES = 16 * 1024;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("X-Frame-Options", "DENY");
        String path = request.getRequestURI();
        boolean docs = path.startsWith("/api/v1/docs") || path.startsWith("/swagger-ui") || path.startsWith("/webjars");
        if (!docs) {
            response.setHeader("Content-Security-Policy",
                    "default-src 'self'; style-src 'self'; script-src 'self'; frame-ancestors 'none'; base-uri 'none'");
        }
        if (request.getContentLengthLong() > MAX_BODY_BYTES) {
            response.setStatus(413);
            response.setContentType("application/problem+json");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"type\":\"urn:telos:problem:corpo-grande-demais\",\"title\":\"Corpo grande demais\","
                    + "\"status\":413,\"code\":\"CORPO_GRANDE_DEMAIS\","
                    + "\"detail\":\"O corpo da requisição excede o limite de 16 KB.\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
