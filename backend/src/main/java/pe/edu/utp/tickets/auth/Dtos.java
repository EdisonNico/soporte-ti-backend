package pe.edu.utp.tickets.auth;

import jakarta.validation.constraints.*;
import pe.edu.utp.tickets.model.Usuario;

/** Datos que entran y salen de la API. */
public final class Dtos {
    private Dtos() { }

    public record Registro(@NotBlank @Size(max = 100) String nombre,
                           @NotBlank @Email @Size(max = 254) String email,
                           @NotBlank @Size(min = 10, max = 72) String password) { }

    public record Verificacion(@NotBlank @Email String email,
                               @NotBlank @Pattern(regexp = "\\d{6}") String codigo) { }

    public record Login(@NotBlank @Email String email, @NotBlank @Size(max = 72) String password) { }

    /** Datos públicos del usuario (sin hash de contraseña). */
    public record Perfil(String nombre, String email, String rol) {
        static Perfil de(Usuario u) {
            return new Perfil(u.getNombre(), u.getEmail(), u.getRol().name());
        }
    }

    public record Sesion(String token, Perfil usuario) { }
}
