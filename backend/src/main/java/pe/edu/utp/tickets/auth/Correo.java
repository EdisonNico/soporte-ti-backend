package pe.edu.utp.tickets.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import pe.edu.utp.tickets.model.Proposito;

/** Envía el código después de guardar los datos y en segundo plano. */
@Component
public class Correo {
    private static final Logger log = LoggerFactory.getLogger(Correo.class);
    private final JavaMailSender sender;
    private final String remitente;

    public Correo(JavaMailSender sender, @Value("${app.mail-from}") String remitente) {
        this.sender = sender;
        this.remitente = remitente;
    }

    /** Aviso interno; el código nunca se escribe en los logs. */
    public record CodigoGenerado(String email, String codigo, Proposito proposito) { }

    @Async
    @TransactionalEventListener
    public void enviar(CodigoGenerado evento) {
        SimpleMailMessage m = new SimpleMailMessage();
        m.setFrom(remitente);
        m.setTo(evento.email());
        m.setSubject(switch (evento.proposito()) {
            case RECUPERACION -> "Recupera tu contraseña";
            case LOGIN -> "Código para iniciar sesión";
            default -> "Tu código de verificación";
        });
        m.setText("Tu código es " + evento.codigo() + ". Vence en 90 segundos y sirve una sola vez. Si no lo pediste, ignora este correo.");
        try {
            sender.send(m);
        } catch (MailException e) {
            log.error("No se pudo enviar el correo: {}", e.getMessage());
        }
    }
}
