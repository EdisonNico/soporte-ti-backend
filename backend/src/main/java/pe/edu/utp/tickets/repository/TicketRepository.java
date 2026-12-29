package pe.edu.utp.tickets.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.tickets.model.Ticket;

/** Consultas de tickets. */
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    // Cada usuario ve solo sus propios tickets
    List<Ticket> findByCreadorIdOrderByCreadoEnDesc(Long creadorId);
}
