package pe.edu.utp.tickets.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import pe.edu.utp.tickets.error.ApiException;
import pe.edu.utp.tickets.model.Rol;
import pe.edu.utp.tickets.model.Usuario;
import pe.edu.utp.tickets.repository.RefreshTokenRepository;
import pe.edu.utp.tickets.repository.UsuarioRepository;

/** Panel de administración de usuarios (solo ADMIN). */
@RestController
@RequestMapping("/api/usuarios")
@Transactional
public class UsuarioAdminController {
    private final UsuarioRepository usuarios;
    private final RefreshTokenRepository tokens;

    private final JdbcTemplate sql;

    public UsuarioAdminController(UsuarioRepository usuarios, RefreshTokenRepository tokens, JdbcTemplate sql) {
        this.sql = sql;
        this.usuarios = usuarios;
        this.tokens = tokens;
    }

    public record Vista(Long id, String nombre, String email, Rol rol) {
        static Vista de(Usuario u) { return new Vista(u.getId(), u.getNombreCompleto(), u.getEmail(), u.getRol()); }
    }

    public record CambioRol(@NotNull Rol rol) { }

    @GetMapping
    public List<Vista> listar() {
        return usuarios.findAll(Sort.by("email")).stream().map(Vista::de).toList();
    }

    @PatchMapping("/{id}")
    public Vista cambiarRol(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id, @Valid @RequestBody CambioRol d) {
        // Evita que el admin se quite sus propios permisos
        if (id.toString().equals(jwt.getSubject()))
            throw new ApiException(HttpStatus.BAD_REQUEST, "No puedes cambiar tu propio rol");
        if (d.rol() == Rol.ADMIN)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Solo puede existir un administrador");
        Usuario u = usuarios.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        u.cambiarRol(d.rol());
        tokens.revocarTodos(id);      // obliga a iniciar sesión otra vez
        return Vista.de(u);           // el JWT anterior dura como máximo 15 minutos
    }

    /** Elimina la cuenta. Sus códigos y sesiones se borran; sus tickets se conservan. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        Usuario u = usuarios.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        if (u.getRol() == Rol.ADMIN)
            throw new ApiException(HttpStatus.BAD_REQUEST, "No se puede eliminar al administrador");
        sql.update("DELETE FROM tickets.intentos_login WHERE email = ?", u.getEmail());
        usuarios.delete(u);
    }
}
