package pe.edu.utp.tickets.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Código de verificación de un solo uso. */
@Entity
@Table(name = "codigos_otp")
public class CodigoOtp {
    private static final int MAX_INTENTOS = 5;

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Usuario usuario;
    private String codigoHash;
    @Enumerated(EnumType.STRING)
    private Proposito proposito;
    private int intentos;
    private boolean usado;
    private Instant expiraEn;
    private Instant creadoEn = Instant.now();

    protected CodigoOtp() { }

    public CodigoOtp(Usuario usuario, Proposito proposito, String codigoHash, Instant expiraEn) {
        this.proposito = proposito;
        this.usuario = usuario;
        this.codigoHash = codigoHash;
        this.expiraEn = expiraEn;
    }

    /** Un código sirve si no se usó, no venció y le quedan intentos. */
    public boolean estaVigente() {
        return !usado && intentos < MAX_INTENTOS && Instant.now().isBefore(expiraEn);
    }

    public String getCodigoHash() { return codigoHash; }
    public void registrarIntento() { intentos++; }
    public void marcarUsado() { usado = true; }
}
