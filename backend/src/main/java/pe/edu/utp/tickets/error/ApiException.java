package pe.edu.utp.tickets.error;

import org.springframework.http.HttpStatus;

/** Error esperado, con un mensaje seguro para el usuario. */
public class ApiException extends RuntimeException {
    private final HttpStatus estado;

    public ApiException(HttpStatus estado, String mensaje) {
        super(mensaje);
        this.estado = estado;
    }

    public HttpStatus getEstado() { return estado; }
}
