package app.telos.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Limite real do tamanho do corpo (inclusive em transferência em pedaços, sem Content-Length) e cabeçalhos de
 * segurança. CORS permanece fechado (mesma origem). Respostas da API nunca são guardadas em cache.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebHardeningFilter extends OncePerRequestFilter {

    static final int MAX_BODY_BYTES = 16 * 1024;
    private static final Set<String> BODY_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=(), payment=()");
        response.setHeader("Cross-Origin-Opener-Policy", "same-origin");
        response.setHeader("Cross-Origin-Resource-Policy", "same-origin");
        String path = request.getRequestURI();
        boolean docs = path.startsWith("/api/v1/docs") || path.startsWith("/swagger-ui") || path.startsWith("/webjars");
        if (!docs) {
            response.setHeader("Content-Security-Policy", "default-src 'self'; style-src 'self'; script-src 'self'; "
                    + "object-src 'none'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'");
        }
        if (path.startsWith("/api/")) {
            response.setHeader("Cache-Control", "no-store");
        }

        HttpServletRequest effective = request;
        long declared = request.getContentLengthLong();
        if (BODY_METHODS.contains(request.getMethod()) && declared != 0) {
            if (declared > MAX_BODY_BYTES) {
                tooLarge(response);
                return;
            }
            if (declared < 0) {
                // Sem Content-Length (transferência em pedaços): lê no máximo o limite + 1 byte antes de aceitar.
                byte[] data = request.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
                if (data.length > MAX_BODY_BYTES) {
                    tooLarge(response);
                    return;
                }
                effective = new CachedBodyRequest(request, data);
            }
        }
        chain.doFilter(effective, response);
    }

    private static void tooLarge(HttpServletResponse response) throws IOException {
        ProblemResponses.write(response, 413, "CORPO_GRANDE_DEMAIS", "Corpo grande demais",
                "O corpo da requisição excede o limite de 16 KB.");
    }

    /** Corpo já lido (e dentro do limite), entregue de novo ao restante da cadeia. */
    private static final class CachedBodyRequest extends HttpServletRequestWrapper {

        private final byte[] body;

        CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream in = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return in.read();
                }

                @Override
                public int read(byte[] b, int off, int len) {
                    return in.read(b, off, len);
                }

                @Override
                public boolean isFinished() {
                    return in.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener listener) {
                    throw new IllegalStateException("Leitura assíncrona não suportada.");
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            String enc = getCharacterEncoding();
            Charset cs = enc == null ? StandardCharsets.UTF_8 : Charset.forName(enc);
            return new BufferedReader(new InputStreamReader(getInputStream(), cs));
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }
    }
}
