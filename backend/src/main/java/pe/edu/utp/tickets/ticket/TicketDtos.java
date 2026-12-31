package pe.edu.utp.tickets.ticket;

import jakarta.validation.constraints.*;
import pe.edu.utp.tickets.model.*;

/** Datos que entran y salen de la API de tickets. */
public final class TicketDtos {
    private TicketDtos() { }

    public record Nuevo(@NotBlank @Size(max = 150) String titulo,
                        @NotBlank @Size(max = 2000) String descripcion,
                        @NotNull Prioridad prioridad) { }

    public record CambioEstado(@NotNull Estado estado) { }

    public record Vista(Long id, String titulo, String descripcion, String creador,
                        Prioridad prioridad, Estado estado) {
        static Vista de(Ticket t) {
            return new Vista(t.getId(), t.getTitulo(), t.getDescripcion(), 
                    t.getCreador() == null ? "Usuario eliminado" : t.getCreador().getEmail(),
                   
                    t.getPrioridad(), t.getEstado());
        }
    }
}
