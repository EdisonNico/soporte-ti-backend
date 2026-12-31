package pe.edu.utp.tickets.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.util.Base64;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/** Reglas de seguridad: todo está bloqueado salvo lo permitido. */
@Configuration
@EnableAsync
public class SecurityConfig {

    @Bean
    SecurityFilterChain filtro(HttpSecurity http) throws Exception {
        return http
            // La única cookie es SameSite=Strict; el resto usa el token en la cabecera
            .csrf(csrf -> csrf.disable())
            // La API no guarda sesiones en el servidor
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers(HttpMethod.PATCH, "/api/tickets/**").hasAnyRole("TECNICO", "ADMIN")
                // Solo el usuario reporta incidencias; soporte las atiende
                .requestMatchers(HttpMethod.POST, "/api/tickets").hasRole("USUARIO")
                .requestMatchers("/api/tickets/**").authenticated()
                .requestMatchers("/api/usuarios/**").hasRole("ADMIN")
                .anyRequest().denyAll())
            .oauth2ResourceServer(o -> o
                .bearerTokenResolver(lectorToken())
                .jwt(j -> j.jwtAuthenticationConverter(conversorRol())))
            .build();
    }

    /** En /api/auth se ignora el JWT: un token vencido no debe impedir renovarlo. */
    private BearerTokenResolver lectorToken() {
        DefaultBearerTokenResolver normal = new DefaultBearerTokenResolver();
        return req -> req.getServletPath().startsWith("/api/auth/") ? null : normal.resolve(req);
    }

    /** Convierte el dato "rol" del JWT en un permiso de Spring. */
    private JwtAuthenticationConverter conversorRol() {
        JwtAuthenticationConverter c = new JwtAuthenticationConverter();
        c.setJwtGrantedAuthoritiesConverter(
                jwt -> List.of(new SimpleGrantedAuthority("ROLE_" + jwt.getClaimAsString("rol"))));
        return c;
    }

    /** Clave secreta para firmar (mínimo 32 bytes en Base64). */
    @Bean
    SecretKey claveJwt(@Value("${app.jwt-secret}") String secreto) {
        byte[] bytes = Base64.getDecoder().decode(secreto);
        if (bytes.length < 32) throw new IllegalStateException("JWT_SECRET es demasiado corto");
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey clave) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(clave));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey clave) {
        return NimbusJwtDecoder.withSecretKey(clave).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /** Cifrado de contraseñas y códigos OTP. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /** Evita que Spring cree un usuario con clave por defecto. */
    @Bean
    UserDetailsService sinUsuariosPorDefecto() {
        return new InMemoryUserDetailsManager();
    }
}
