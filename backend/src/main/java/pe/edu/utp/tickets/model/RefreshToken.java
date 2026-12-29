package pe.edu.utp.tickets.model;

import jakarta.persistence.*;
import java.time.Instant;

/** Token de larga duración que permite renovar el JWT. */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Usuario usuario;
    private String tokenHash;
    private boolean revocado;
    private Instant expiraEn;

    protected RefreshToken() { }

    public RefreshToken(Usuario usuario, String tokenHash, Instant expiraEn) {
        this.usuario = usuario;
        this.tokenHash = tokenHash;
        this.expiraEn = expiraEn;
    }

    public Usuario getUsuario() { return usuario; }
    public Instant getExpiraEn() { return expiraEn; }
    public boolean isRevocado() { return revocado; }
    public void revocar() { revocado = true; }
}
