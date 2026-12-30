package pe.edu.utp.tickets.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Persona registrada en el sistema. */
@Entity
@Table(name = "usuarios")
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String apellidos;
    private String email;
    private String passwordHash;          // nunca se guarda la clave en texto plano
    @Enumerated(EnumType.STRING)
    private Rol rol = Rol.USUARIO;        // rol con menos permisos por defecto
    private boolean verificado;           // true tras validar el OTP
    private Instant creadoEn = Instant.now();

    protected Usuario() { }               // requerido por JPA

    public Usuario(String nombre, String apellidos, String email) {
        this.nombre = nombre;
        this.apellidos = apellidos;
        this.email = email.strip().toLowerCase(java.util.Locale.ROOT);
    }

    public Long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getNombreCompleto() { return (nombre + " " + apellidos).strip(); }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Rol getRol() { return rol; }
    public boolean isVerificado() { return verificado; }

    /** Solo para cuentas aún sin verificar. */
    public void actualizarRegistro(String nombre, String apellidos) {
        this.nombre = nombre;
        this.apellidos = apellidos;
    }

    /** Guarda el hash de la contraseña (registro o recuperación). */
    public void cambiarPassword(String passwordHash) { this.passwordHash = passwordHash; }

    /** Cambia el rol (panel de administración y admin inicial). */
    public void cambiarRol(Rol nuevo) { this.rol = nuevo; }

    /** Marca la cuenta como verificada. */
    public void verificar() { this.verificado = true; }
}
