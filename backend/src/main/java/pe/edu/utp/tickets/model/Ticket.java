package pe.edu.utp.tickets.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Incidencia reportada por un usuario. */
@Entity
@Table(name = "tickets")
public class Ticket {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String titulo;
    private String descripcion;
    @Enumerated(EnumType.STRING)
    private Prioridad prioridad;
    @Enumerated(EnumType.STRING)
    private Estado estado = Estado.ABIERTO;
    @ManyToOne(fetch = FetchType.LAZY)
    private Usuario creador;              // null si la cuenta fue eliminada
    @ManyToOne(fetch = FetchType.LAZY)
    private Usuario asignado;             // técnico responsable (opcional)
    private Instant creadoEn = Instant.now();
    private Instant actualizadoEn = Instant.now();

    protected Ticket() { }

    public Ticket(String titulo, String descripcion, Prioridad prioridad, Usuario creador) {
        this.titulo = titulo;
        this.descripcion = descripcion;
        this.prioridad = prioridad;
        this.creador = creador;
    }

    /** Cambia el estado y registra la fecha. */
    public void cambiarEstado(Estado nuevo) {
        this.estado = nuevo;
        this.actualizadoEn = Instant.now();
    }

    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getDescripcion() { return descripcion; }
    public Prioridad getPrioridad() { return prioridad; }
    public Estado getEstado() { return estado; }
    public Usuario getCreador() { return creador; }
    public Usuario getAsignado() { return asignado; }
}
