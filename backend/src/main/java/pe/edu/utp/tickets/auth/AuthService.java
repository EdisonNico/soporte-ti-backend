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
    private static final Duration VIDA_OTP = Duration.ofMinutes(5);
    private static final Duration VIDA_JWT = Duration.ofMinutes(15);
    public static final Duration VIDA_REFRESH = Duration.ofDays(7);

    private final UsuarioRepository usuarios;
    private final CodigoOtpRepository codigos;
    private final RefreshTokenRepository tokens;
    private final PasswordEncoder cifrador;
    private final JwtEncoder jwt;
    private final ApplicationEventPublisher eventos;
    private final SecureRandom azar = new SecureRandom();
    private final String hashFalso;       // iguala el tiempo si el correo no existe

    public AuthService(UsuarioRepository usuarios, CodigoOtpRepository codigos, RefreshTokenRepository tokens,
                       PasswordEncoder cifrador, JwtEncoder jwt, ApplicationEventPublisher eventos) {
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
        // BCrypt admite como máximo 72 bytes (las tildes ocupan 2)
        if (d.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ApiException(HttpStatus.BAD_REQUEST, "La contraseña es demasiado larga");
        String hash = cifrador.encode(d.password());
        String email = normalizar(d.email());
        Usuario u = usuarios.findByEmail(email).orElse(null);
        if (u != null) {
            if (u.isVerificado()) return;
            Instant ahora = Instant.now();
            // Máximo 1 código por minuto y 5 por hora
            if (codigos.countByUsuarioIdAndCreadoEnAfter(u.getId(), ahora.minusSeconds(60)) > 0
                    || codigos.countByUsuarioIdAndCreadoEnAfter(u.getId(), ahora.minus(Duration.ofHours(1))) >= 5) return;
            u.actualizarRegistro(d.nombre().strip(), hash);
        } else {
            u = usuarios.save(new Usuario(d.nombre().strip(), email, hash));
        }
        String codigo = String.format("%06d", azar.nextInt(1_000_000));
        codigos.save(new CodigoOtp(u, cifrador.encode(codigo), Instant.now().plus(VIDA_OTP)));
        eventos.publishEvent(new Correo.CodigoGenerado(email, codigo));
    }

    public void verificar(Dtos.Verificacion d) {
        ApiException error = new ApiException(HttpStatus.BAD_REQUEST, "Código incorrecto o vencido");
        Usuario u = usuarios.findByEmail(normalizar(d.email())).orElseThrow(() -> error);
        CodigoOtp otp = codigos.findFirstByUsuarioIdOrderByCreadoEnDesc(u.getId()).orElseThrow(() -> error);
        if (!otp.estaVigente()) throw error;
        otp.registrarIntento();
        if (!cifrador.matches(d.codigo(), otp.getCodigoHash())) throw error;
        otp.marcarUsado();
        u.verificar();
    }

    public Resultado login(Dtos.Login d) {
        Usuario u = usuarios.findByEmail(normalizar(d.email())).orElse(null);
        boolean correcta = d.password().getBytes(StandardCharsets.UTF_8).length <= 72
                && cifrador.matches(d.password(), u == null ? hashFalso : u.getPasswordHash());
        if (u == null || !correcta || !u.isVerificado())
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Credenciales no válidas");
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
        byte[] bytes = new byte[32];
        azar.nextBytes(bytes);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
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
