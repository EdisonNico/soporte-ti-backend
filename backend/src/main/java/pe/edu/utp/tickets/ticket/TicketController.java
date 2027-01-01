package pe.edu.utp.tickets.ticket;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import pe.edu.utp.tickets.error.ApiException;
import pe.edu.utp.tickets.model.Ticket;
import pe.edu.utp.tickets.repository.TicketRepository;
import pe.edu.utp.tickets.repository.UsuarioRepository;

/** Gestión de incidencias. El usuario sale del JWT, nunca de los datos enviados. */
@RestController
@RequestMapping("/api/tickets")
@Transactional
public class TicketController {
    private final TicketRepository tickets;
    private final UsuarioRepository usuarios;

    public TicketController(TicketRepository tickets, UsuarioRepository usuarios) {
        this.tickets = tickets;
        this.usuarios = usuarios;
    }

    /** El usuario ve los suyos; técnico y admin ven todos. */
    @GetMapping
    public List<TicketDtos.Vista> listar(Authentication auth, @AuthenticationPrincipal Jwt jwt) {
        // Usa el rol actual de la base, no el que viaja en el token
        boolean soloPropios = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_USUARIO".equals(a.getAuthority()));
        List<Ticket> lista = soloPropios
                ? tickets.findByCreadorIdOrderByCreadoEnDesc(Long.valueOf(jwt.getSubject()))
                : tickets.findAllByOrderByCreadoEnDesc();
        return lista.stream().map(TicketDtos.Vista::de).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketDtos.Vista crear(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody TicketDtos.Nuevo d) {
        var creador = usuarios.findById(Long.valueOf(jwt.getSubject()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Sesión no válida"));
        Ticket t = new Ticket(d.titulo().strip(), d.descripcion().strip(), d.prioridad(), creador);
        return TicketDtos.Vista.de(tickets.save(t));
    }

    /** Solo técnico o admin (se controla en SecurityConfig). */
    @PatchMapping("/{id}")
    public TicketDtos.Vista cambiarEstado(@PathVariable Long id, @Valid @RequestBody TicketDtos.CambioEstado d) {
        Ticket t = tickets.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ticket no encontrado"));
        t.cambiarEstado(d.estado());
        return TicketDtos.Vista.de(t);
    }
}
