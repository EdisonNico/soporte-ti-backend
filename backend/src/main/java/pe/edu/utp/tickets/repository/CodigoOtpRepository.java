package pe.edu.utp.tickets.repository;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.tickets.model.CodigoOtp;

/** Consultas de códigos OTP. */
public interface CodigoOtpRepository extends JpaRepository<CodigoOtp, Long> {
    // Cuántos códigos se enviaron desde una fecha
    long countByUsuarioIdAndCreadoEnAfter(Long usuarioId, Instant desde);
    // El código más reciente, bloqueado para contar bien los intentos
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<CodigoOtp> findFirstByUsuarioIdOrderByCreadoEnDesc(Long usuarioId);
}
