package pe.edu.utp.tickets.auth;

import jakarta.validation.Valid;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** Rutas públicas de autenticación. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService servicio;
    private final boolean cookieSegura;

    public AuthController(AuthService servicio, @Value("${app.cookie-secure}") boolean cookieSegura) {
        this.servicio = servicio;
        this.cookieSegura = cookieSegura;
    }

    @PostMapping("/registro")
    void registro(@Valid @RequestBody Dtos.Registro d) { servicio.registrar(d); }

    @PostMapping("/verificar")
    Dtos.Permiso verificar(@Valid @RequestBody Dtos.Verificacion d) { return servicio.verificar(d); }

    @PostMapping("/recuperar")
    void recuperar(@Valid @RequestBody Dtos.Correo d) { servicio.recuperar(d); }

    @PostMapping("/contrasena")
    void contrasena(@Valid @RequestBody Dtos.Contrasena d) { servicio.guardarContrasena(d); }

    @PostMapping("/login")
    void login(@Valid @RequestBody Dtos.Login d) {
        servicio.login(d);     // solo envía el código
    }

    @PostMapping("/login/codigo")
    ResponseEntity<Dtos.Sesion> confirmar(@Valid @RequestBody Dtos.CodigoLogin d) {
        return conCookie(servicio.confirmarLogin(d));
    }

    @PostMapping("/refresh")
    ResponseEntity<Dtos.Sesion> refresh(@CookieValue(name = "refresh", required = false) String token) {
        return conCookie(servicio.renovar(token));
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@CookieValue(name = "refresh", required = false) String token) {
        servicio.salir(token);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString()).build();
    }

    private ResponseEntity<Dtos.Sesion> conCookie(AuthService.Resultado r) {
        ResponseCookie c = cookie(r.refresh(), Duration.between(Instant.now(), r.expira()));
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, c.toString()).body(r.sesion());
    }

    /** HttpOnly: JavaScript no puede leerla. Strict: no viaja desde otros sitios. */
    private ResponseCookie cookie(String valor, Duration duracion) {
        return ResponseCookie.from("refresh", valor)
                .httpOnly(true).secure(cookieSegura).sameSite("Strict")
                .path("/api/auth").maxAge(duracion).build();
    }
}
