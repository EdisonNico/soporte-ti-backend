package pe.edu.utp.tickets.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.tickets.model.RefreshToken;

/** Consultas de refresh tokens. */
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)   // evita usar el mismo token dos veces a la vez
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    /** Cierra todas las sesiones de un usuario. */
    @Modifying(flushAutomatically = true)
    @Query("update RefreshToken r set r.revocado = true where r.usuario.id = :id")
    void revocarTodos(@Param("id") Long usuarioId);
}
