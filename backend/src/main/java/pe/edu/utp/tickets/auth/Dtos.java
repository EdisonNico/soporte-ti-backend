package pe.edu.utp.tickets.auth;

import jakarta.validation.constraints.*;
import pe.edu.utp.tickets.model.Proposito;
import pe.edu.utp.tickets.model.Usuario;

/** Datos que entran y salen de la API. */
public final class Dtos {
    private Dtos() { }

    /** Mínimo 10: minúscula, mayúscula, número y carácter especial. */
    public static final String CLAVE_SEGURA = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{10,72}$";

    public record Correo(@NotBlank @Email String email) { }

    /** Paso 1: datos personales, todavía sin contraseña. */
    public record Registro(@NotBlank @Size(max = 100) String nombre,
                           @NotBlank @Size(max = 100) String apellidos,
                           @NotBlank @Email @Size(max = 254) String email) { }

    /** Paso 2: código recibido por correo. */
    public record Verificacion(@NotBlank @Email String email,
                               @NotBlank @Pattern(regexp = "\\d{6}") String codigo,
                               @NotNull Proposito proposito) { }

    /** Permiso temporal para crear la contraseña. */
    public record Permiso(String token) { }

    /** Paso 3: llega una sola contraseña (la repetición se compara en el navegador). */
    public record Contrasena(@NotBlank @Email String email,
                             @NotBlank @Size(max = 72) String token,
                             @NotBlank @Pattern(regexp = CLAVE_SEGURA) String password) { }

    public record Login(@NotBlank @Email String email, @NotBlank @Size(max = 72) String password) { }

    /** Datos públicos del usuario (sin hash de contraseña). */
    public record Perfil(String nombre, String email, String rol) {
        static Perfil de(Usuario u) {
            return new Perfil(u.getNombreCompleto(), u.getEmail(), u.getRol().name());
        }
    }

    /** Segundo paso del login: código recibido por correo. */
    public record CodigoLogin(@NotBlank @Email String email,
                              @NotBlank @Pattern(regexp = "\\d{6}") String codigo) { }

    public record Sesion(String token, Perfil usuario) { }
}
