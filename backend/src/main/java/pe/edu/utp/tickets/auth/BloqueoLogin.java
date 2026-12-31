package pe.edu.utp.tickets.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** 5 fallos: espera 1 minuto. 3 fallos más: espera 10 minutos. */
@Component
public class BloqueoLogin {
    private final JdbcTemplate sql;

    public BloqueoLogin(JdbcTemplate sql) { this.sql = sql; }

    /** Segundos que faltan para volver a intentar (0 = puede intentar). */
    public int segundosRestantes(String email) {
        sql.update("INSERT INTO tickets.intentos_login (email) VALUES (?) ON CONFLICT DO NOTHING", email);
        // FOR UPDATE: dos intentos simultáneos se atienden uno por uno
        Integer segundos = sql.queryForObject("""
                SELECT GREATEST(0, COALESCE(CEIL(EXTRACT(EPOCH FROM bloqueado_hasta - now())), 0))::int
                FROM tickets.intentos_login WHERE email = ? FOR UPDATE""", Integer.class, email);
        return segundos == null ? 0 : segundos;
    }

    /** Suma un fallo y devuelve los minutos de bloqueo que correspondan. */
    public int registrarFallo(String email) {
        Integer previos = sql.queryForObject(
                "SELECT fallos FROM tickets.intentos_login WHERE email = ?", Integer.class, email);
        int fallos = (previos == null ? 0 : previos) + 1;
        int minutos = fallos == 5 ? 1 : fallos >= 8 ? 10 : 0;
        sql.update("""
                UPDATE tickets.intentos_login
                SET fallos = ?, bloqueado_hasta = CASE WHEN ? > 0 THEN now() + make_interval(mins => ?) END
                WHERE email = ?""", fallos >= 8 ? 0 : fallos, minutos, minutos, email);
        return minutos;
    }

    /** Se limpia al entrar bien o al cambiar la contraseña. */
    public void limpiar(String email) {
        sql.update("DELETE FROM tickets.intentos_login WHERE email = ?", email);
    }
}
