package pe.edu.utp.tickets.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Máximo 20 peticiones por minuto y por IP en las rutas de autenticación.
 * Al desplegar (fase 5) hay que configurar la IP real detrás del proxy.
 */
@Component
public class LimitePeticiones extends OncePerRequestFilter {
    private static final int MAXIMO = 20;
    private final Map<String, Integer> conteo = new ConcurrentHashMap<>();
    private long minuto;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest req) {
        return !req.getServletPath().startsWith("/api/auth/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain cadena)
            throws ServletException, IOException {
        if (superaLimite(req.getRemoteAddr())) {
            res.setStatus(429);
            res.setContentType("application/json;charset=UTF-8");
            res.getWriter().write("{\"mensaje\":\"Demasiados intentos, espera un minuto\"}");
            return;
        }
        cadena.doFilter(req, res);
    }

    private synchronized boolean superaLimite(String ip) {
        long actual = System.currentTimeMillis() / 60_000;
        if (actual != minuto) {       // cada minuto se reinicia el conteo
            conteo.clear();
            minuto = actual;
        }
        return conteo.merge(ip, 1, Integer::sum) > MAXIMO;
    }
}
