package pe.edu.utp.tickets.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.tickets.auth.Dtos;
import pe.edu.utp.tickets.model.Rol;
import pe.edu.utp.tickets.model.Usuario;
import pe.edu.utp.tickets.repository.UsuarioRepository;

/** Al arrancar, crea el único administrador con los datos del archivo .env. */
@Component
public class AdminInicial implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);
    private final UsuarioRepository usuarios;
    private final PasswordEncoder cifrador;
    private final String email;
    private final String password;

    public AdminInicial(UsuarioRepository usuarios, PasswordEncoder cifrador,
                        @Value("${app.admin-email}") String email,
                        @Value("${app.admin-password}") String password) {
        this.usuarios = usuarios;
        this.cifrador = cifrador;
        this.email = email.strip().toLowerCase(java.util.Locale.ROOT);
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarios.existsByRol(Rol.ADMIN)) return;   // ya existe: no se toca
        if (email.isEmpty() || password.isEmpty()) {
            log.warn("Sin administrador: define ADMIN_EMAIL y ADMIN_PASSWORD en .env");
            return;
        }
        if (!password.matches(Dtos.CLAVE_SEGURA))
            throw new IllegalStateException("ADMIN_PASSWORD no cumple los requisitos de seguridad");
        Usuario admin = usuarios.findByEmail(email)
                .orElseGet(() -> new Usuario("Administrador", "", email));
        admin.cambiarPassword(cifrador.encode(password));
        admin.verificar();
        admin.cambiarRol(Rol.ADMIN);
        usuarios.save(admin);
        log.info("Administrador creado");
    }
}
