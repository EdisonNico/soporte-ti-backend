package pe.edu.utp.tickets.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.tickets.error.ApiException;
import pe.edu.utp.tickets.model.*;
import pe.edu.utp.tickets.repository.*;

/** Lógica de registro, verificación y sesiones. */
@Service
// noRollbackFor: los intentos fallidos y las revocaciones deben guardarse igual
@Transactional(noRollbackFor = ApiException.class)
public class AuthService {
    private static final Duration VIDA_OTP = Duration.ofSeconds(90);
    private static final Duration VIDA_PERMISO = Duration.ofMinutes(10);
    private static final Duration VIDA_JWT = Duration.ofMinutes(15);
    private static final Duration VIDA_REFRESH = Duration.ofDays(7);

    private final UsuarioRepository usuarios;
    private final CodigoOtpRepository codigos;
    private final RefreshTokenRepository tokens;
    private final PasswordEncoder cifrador;
    private final JwtEncoder jwt;
    private final ApplicationEventPublisher eventos;
    private final BloqueoLogin bloqueo;
    private final SecureRandom azar = new SecureRandom();
    private final String hashFalso;       // iguala el tiempo si el correo no existe

    public AuthService(UsuarioRepository usuarios, CodigoOtpRepository codigos, RefreshTokenRepository tokens,
                       PasswordEncoder cifrador, JwtEncoder jwt, ApplicationEventPublisher eventos,
                       BloqueoLogin bloqueo) {
        this.bloqueo = bloqueo;
        this.usuarios = usuarios;
        this.codigos = codigos;
        this.tokens = tokens;
        this.cifrador = cifrador;
        this.jwt = jwt;
        this.eventos = eventos;
        this.hashFalso = cifrador.encode("clave-inexistente");
    }

    /** Resultado de iniciar o renovar sesión. */
    public record Resultado(Dtos.Sesion sesion, String refresh, Instant expira) { }

    /** Responde igual exista o no el correo, para no revelar quién está registrado. */
    public void registrar(Dtos.Registro d) {
        String email = normalizar(d.email());
        String nombre = d.nombre().strip();
        String apellidos = d.apellidos().strip();
        Usuario u = usuarios.findByEmail(email).orElse(null);
        if (u == null) {
            u = usuarios.save(new Usuario(nombre, apellidos, email));
        } else if (u.isVerificado() || !puedeEnviar(u, Proposito.VERIFICACION)) {
            return;
        } else {
            u.actualizarRegistro(nombre, apellidos);
        }
        enviarCodigo(u, Proposito.VERIFICACION);
    }

    /** Valida el código (un solo uso) y entrega el permiso para crear la contraseña. */
    public Dtos.Permiso verificar(Dtos.Verificacion d) {
        if (d.proposito() != Proposito.VERIFICACION && d.proposito() != Proposito.RECUPERACION)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Solicitud no válida");
        Usuario u = validarCodigo(d.email(), d.proposito(), d.codigo());
        String token = aleatorio();
        codigos.save(new CodigoOtp(u, Proposito.CONTRASENA, cifrador.encode(token),
                Instant.now().plus(VIDA_PERMISO)));
        return new Dtos.Permiso(token);
    }

    /** Envía el código de recuperación solo si la cuenta existe (sin avisarlo). */
    public void recuperar(Dtos.Correo d) {
        usuarios.findByEmail(normalizar(d.email()))
                .filter(u -> puedeEnviar(u, Proposito.RECUPERACION))
                .ifPresent(u -> enviarCodigo(u, Proposito.RECUPERACION));
    }

    /** Sirve para el registro y para recuperar la cuenta. */
    public void guardarContrasena(Dtos.Contrasena d) {
        String hash = cifrarClave(d.password());
        Usuario u = validarCodigo(d.email(), Proposito.CONTRASENA, d.token());
        u.cambiarPassword(hash);
        u.verificar();
        bloqueo.limpiar(u.getEmail()); // recuperar la cuenta quita el bloqueo
        tokens.revocarTodos(u.getId()); // cierra las sesiones abiertas
    }

    private String cifrarClave(String password) {
        // BCrypt admite como máximo 72 bytes (las tildes ocupan 2)
        if (password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ApiException(HttpStatus.BAD_REQUEST, "La contraseña es demasiado larga");
        return cifrador.encode(password);
    }

    /** Máximo 1 código por minuto y 5 por hora. */
    private boolean puedeEnviar(Usuario u, Proposito p) {
        Instant ahora = Instant.now();
        return codigos.countByUsuarioIdAndPropositoAndCreadoEnAfter(u.getId(), p, ahora.minusSeconds(60)) == 0
                && codigos.countByUsuarioIdAndPropositoAndCreadoEnAfter(u.getId(), p, ahora.minus(Duration.ofHours(1))) < 5;
    }

    private void enviarCodigo(Usuario u, Proposito p) {
        String codigo = String.format("%06d", azar.nextInt(1_000_000));
        codigos.save(new CodigoOtp(u, p, cifrador.encode(codigo), Instant.now().plus(VIDA_OTP)));
        eventos.publishEvent(new Correo.CodigoGenerado(u.getEmail(), codigo, p));
    }

    /** Revisa vigencia e intentos; si es correcto, lo marca como usado. */
    private Usuario validarCodigo(String email, Proposito p, String codigo) {
        ApiException error = new ApiException(HttpStatus.BAD_REQUEST, "Código incorrecto o vencido");
        Usuario u = usuarios.findByEmail(normalizar(email)).orElseThrow(() -> error);
        CodigoOtp otp = codigos.findFirstByUsuarioIdAndPropositoOrderByCreadoEnDesc(u.getId(), p)
                .orElseThrow(() -> error);
        if (!otp.estaVigente()) throw error;
        otp.registrarIntento();
        if (!cifrador.matches(codigo, otp.getCodigoHash())) throw error;
        otp.marcarUsado();
        return u;
    }

    /** Primer paso: valida la contraseña y envía el código al correo. */
    public void login(Dtos.Login d) {
        String email = normalizar(d.email());
        int espera = bloqueo.segundosRestantes(email);
        if (espera > 0)
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Demasiados intentos. Espera " + (espera > 60 ? (espera + 59) / 60 + " minutos" : espera + " segundos"));
        Usuario u = usuarios.findByEmail(email).orElse(null);
        boolean correcta = d.password().getBytes(StandardCharsets.UTF_8).length <= 72
                && cifrador.matches(d.password(),
                        u == null || u.getPasswordHash() == null ? hashFalso : u.getPasswordHash());
        if (u == null || !correcta || !u.isVerificado()) {
            int minutos = bloqueo.registrarFallo(email);
            if (minutos > 0)
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Demasiados intentos. Espera " + minutos + (minutos == 1 ? " minuto" : " minutos"));
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Credenciales no válidas");
        }
        bloqueo.limpiar(email);
        // Contraseña correcta: falta el código. Máximo 1 cada 30 s y 10 por hora
        Instant ahora = Instant.now();
        if (codigos.countByUsuarioIdAndPropositoAndCreadoEnAfter(u.getId(), Proposito.LOGIN, ahora.minusSeconds(30)) > 0
                || codigos.countByUsuarioIdAndPropositoAndCreadoEnAfter(u.getId(), Proposito.LOGIN, ahora.minus(Duration.ofHours(1))) >= 10)
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Espera antes de pedir otro código");
        enviarCodigo(u, Proposito.LOGIN);
    }

    /** Segundo paso: solo con el código válido se abre la sesión. */
    public Resultado confirmarLogin(Dtos.CodigoLogin d) {
        Usuario u = validarCodigo(d.email(), Proposito.LOGIN, d.codigo());
        return abrirSesion(u, Instant.now().plus(VIDA_REFRESH));
    }

    /** Rotación: cada refresh token sirve una sola vez. */
    public Resultado renovar(String refresh) {
        ApiException error = new ApiException(HttpStatus.UNAUTHORIZED, "Sesión vencida");
        if (refresh == null) throw error;
        RefreshToken t = tokens.findByTokenHash(sha256(refresh)).orElseThrow(() -> error);
        if (t.isRevocado()) {
            // Alguien reutilizó un token: posible robo, se cierran todas las sesiones
            tokens.revocarTodos(t.getUsuario().getId());
            throw error;
        }
        if (Instant.now().isAfter(t.getExpiraEn())) throw error;
        t.revocar();
        // Conserva la fecha límite original: a los 7 días hay que volver a entrar
        return abrirSesion(t.getUsuario(), t.getExpiraEn());
    }

    public void salir(String refresh) {
        if (refresh != null) tokens.findByTokenHash(sha256(refresh)).ifPresent(RefreshToken::revocar);
    }

    private Resultado abrirSesion(Usuario u, Instant expira) {
        String refresh = aleatorio();
        tokens.save(new RefreshToken(u, sha256(refresh), expira));

        Instant ahora = Instant.now();
        JwtClaimsSet datos = JwtClaimsSet.builder()
                .subject(u.getId().toString())
                .claim("rol", u.getRol().name())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(VIDA_JWT))
                .build();
        String token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), datos))
                .getTokenValue();
        return new Resultado(new Dtos.Sesion(token, Dtos.Perfil.de(u)), refresh, expira);
    }

    /** 32 bytes aleatorios en texto. */
    private String aleatorio() {
        byte[] bytes = new byte[32];
        azar.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String normalizar(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static String sha256(String texto) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(texto.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
