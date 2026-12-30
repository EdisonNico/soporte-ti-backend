package pe.edu.utp.tickets.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.tickets.model.Rol;
import pe.edu.utp.tickets.model.Usuario;

/** Consultas de usuarios. */
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    boolean existsByRol(Rol rol);
}
