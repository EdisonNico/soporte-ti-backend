package pe.edu.utp.tickets.repository;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.tickets.model.Ticket;

/** Consultas de tickets. */
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    // EntityGraph trae al creador en la misma consulta
    @EntityGraph(attributePaths = "creador")
    List<Ticket> findAllByOrderByCreadoEnDesc();
    // Cada usuario ve solo sus propios tickets
    @EntityGraph(attributePaths = "creador")
    List<Ticket> findByCreadorIdOrderByCreadoEnDesc(Long creadorId);
}
