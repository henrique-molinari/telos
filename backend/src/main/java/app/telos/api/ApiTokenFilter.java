package app.telos.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Exige a chave de acesso (Authorization: Bearer) em toda a API, exceto saúde e aviso legal. Negar por padrão:
 * com requireApiToken (perfil prod) a aplicação não inicia sem uma chave de ao menos 32 caracteres. A comparação é
 * em tempo constante. Sem chave configurada (só desenvolvimento local) a API fica aberta, e isso é registrado no log.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class ApiTokenFilter extends OncePerRequestFilter {

    static final int MIN_TOKEN_CHARS = 32;
    private static final Logger log = LoggerFactory.getLogger(ApiTokenFilter.class);

    private final byte[] expected;

    public ApiTokenFilter(ApiSecurityProperties props) {
        String token = props.apiToken() == null ? "" : props.apiToken().trim();
        if (token.isEmpty()) {
            if (props.requireApiToken()) {
                throw new IllegalStateException("TELOS_API_TOKEN é obrigatório neste perfil (mínimo de "
                        + MIN_TOKEN_CHARS + " caracteres; gere com: openssl rand -base64 32).");
            }
            this.expected = null;
            log.warn("API SEM chave de acesso (TELOS_API_TOKEN vazio). Use apenas em desenvolvimento local.");
        } else {
            if (token.length() < MIN_TOKEN_CHARS) {
                throw new IllegalStateException("TELOS_API_TOKEN deve ter ao menos " + MIN_TOKEN_CHARS + " caracteres.");
            }
            this.expected = sha256(token);
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return expected == null || !path.startsWith("/api/")
                || path.equals("/api/v1/health") || path.equals("/api/v1/legal-notice");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        boolean ok = header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)
                && MessageDigest.isEqual(sha256(header.substring(7).trim()), expected);
        if (!ok) {
            log.warn("Requisição sem credencial válida recusada em {} {}", LogSafe.clean(request.getMethod()), LogSafe.clean(request.getRequestURI()));
            response.setHeader("WWW-Authenticate", "Bearer");
            ProblemResponses.write(response, 401, "NAO_AUTENTICADO", "Não autenticado",
                    "Informe a chave de acesso no cabeçalho Authorization (Bearer).");
            return;
        }
        chain.doFilter(request, response);
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
