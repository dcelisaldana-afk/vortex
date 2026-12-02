package com.vortex.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.format.DateTimeFormatter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.vortex.entity.Compra;
import com.vortex.entity.DetalleCompra;
import com.vortex.entity.Reembolso;
import com.vortex.entity.Usuario;

/**
 * API de correo de VORTEX. Tiene dos formas de enviar:
 *  1. En el computador: Spring Mail + SMTP de Gmail (vortex.correo.habilitado=true y spring.mail.*).
 *  2. Publicado en Render: la API HTTPS de Brevo (variable VORTEX_CORREO_BREVO_CLAVE), porque
 *     los planes gratis de Render bloquean los puertos SMTP (25, 465 y 587).
 * Si no hay nada configurado el correo no se envia: se escribe en la consola ([CORREO SIMULADO]).
 * Si el envio falla, se registra el error pero la operacion del usuario NO se cae.
 */
@Service
public class CorreoService {

    private static final Logger log = LoggerFactory.getLogger(CorreoService.class);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final boolean habilitado;
    private final String remitente;
    private final String claveBrevo;
    private final String urlBase;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public CorreoService(ObjectProvider<JavaMailSender> mailSender,
                         @Value("${vortex.correo.habilitado:false}") boolean habilitado,
                         @Value("${vortex.correo.remitente:${spring.mail.username:}}") String remitente,
                         @Value("${vortex.correo.brevo.clave:}") String claveBrevo,
                         @Value("${vortex.url-base:http://localhost:8080}") String urlBase) {
        this.mailSender = mailSender;
        this.habilitado = habilitado;
        this.remitente = remitente == null ? "" : remitente.trim();
        this.claveBrevo = claveBrevo == null ? "" : claveBrevo.trim();
        this.urlBase = urlBase.endsWith("/") ? urlBase.substring(0, urlBase.length() - 1) : urlBase;
    }

    /** HU-02: correo de bienvenida al registrarse. Devuelve true si se envio. */
    public boolean enviarBienvenida(Usuario usuario) {
        String asunto = "¡Bienvenido a VORTEX, " + usuario.getNombre() + "!";
        String cuerpo = "Hola " + usuario.getNombre() + ",\n\n"
                + "Tu cuenta de VORTEX quedó creada con el correo " + usuario.getCorreo() + ".\n"
                + "Ya puedes iniciar sesión, explorar el catálogo y armar tu biblioteca de juegos.\n\n"
                + "Si no fuiste tú quien creó esta cuenta, ignora este mensaje.\n\n"
                + "— El equipo de VORTEX";
        return enviar(usuario.getCorreo(), asunto, cuerpo);
    }

    /** HU-10: correo de confirmacion con el resumen de la compra. Devuelve true si se envio. */
    public boolean enviarConfirmacionCompra(Compra compra) {
        Usuario usuario = compra.getUsuario();
        StringBuilder cuerpo = new StringBuilder();
        cuerpo.append("Hola ").append(usuario.getNombre()).append(",\n\n")
              .append("¡Gracias por tu compra en VORTEX! Estos juegos ya están en tu biblioteca:\n\n");
        for (DetalleCompra d : compra.getDetalles()) {
            cuerpo.append("  • ").append(d.getJuego().getTitulo())
                  .append("  ").append(Pesos.formato(d.getPrecio())).append("\n");
        }
        cuerpo.append("\nTotal pagado: ").append(Pesos.formato(compra.getTotal())).append("\n")
              .append("Referencia: ").append(compra.getReferencia()).append("\n")
              .append("Fecha: ").append(compra.getFecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"))).append("\n")
              .append("Medio de pago: ").append(compra.getMetodoPago()).append(" (pago simulado)\n\n")
              .append("Ve tu biblioteca en ").append(urlBase).append("/biblioteca\n\n")
              .append("— El equipo de VORTEX");
        return enviar(usuario.getCorreo(), "Confirmación de tu compra " + compra.getReferencia(), cuerpo.toString());
    }

    /** HU-14: confirma al Cliente que su solicitud de reembolso fue recibida. */
    public boolean enviarSolicitudReembolso(Reembolso r) {
        Usuario usuario = r.getCompra().getUsuario();
        String cuerpo = "Hola " + usuario.getNombre() + ",\n\n"
                + "Recibimos tu solicitud de reembolso de la compra " + r.getCompra().getReferencia()
                + " por " + Pesos.formato(r.getCompra().getTotal()) + ".\n"
                + "Motivo: " + r.getMotivo() + "\n\n"
                + "Nuestro equipo de Soporte la revisará y te responderá por este medio.\n\n"
                + "— Soporte VORTEX";
        return enviar(usuario.getCorreo(), "Recibimos tu solicitud de reembolso " + r.getCompra().getReferencia(), cuerpo);
    }

    /** HU-14: respuesta de Soporte (aprobado o rechazado). */
    public boolean enviarRespuestaReembolso(Reembolso r) {
        Usuario usuario = r.getCompra().getUsuario();
        boolean aprobado = Reembolso.APROBADO.equals(r.getEstado());
        StringBuilder cuerpo = new StringBuilder();
        cuerpo.append("Hola ").append(usuario.getNombre()).append(",\n\n")
              .append("Tu solicitud de reembolso de la compra ").append(r.getCompra().getReferencia())
              .append(aprobado ? " fue APROBADA.\n" : " fue RECHAZADA.\n");
        if (aprobado) {
            cuerpo.append("Se devolverán ").append(Pesos.formato(r.getCompra().getTotal()))
                  .append(" a tu medio de pago (simulado) y estos juegos salieron de tu biblioteca:\n");
            for (DetalleCompra d : r.getCompra().getDetalles()) {
                cuerpo.append("  • ").append(d.getJuego().getTitulo()).append("\n");
            }
        }
        cuerpo.append("\nRespuesta de Soporte: ").append(r.getRespuesta()).append("\n\n— Soporte VORTEX");
        return enviar(usuario.getCorreo(), "Respuesta a tu reembolso " + r.getCompra().getReferencia()
                + (aprobado ? ": aprobado" : ": rechazado"), cuerpo.toString());
    }

    public boolean enviar(String para, String asunto, String cuerpo) {
        if (!claveBrevo.isEmpty() && !remitente.isEmpty()) {
            return enviarConBrevo(para, asunto, cuerpo);
        }
        if (!habilitado || remitente.isEmpty()) {
            log.info("[CORREO SIMULADO] Para: {} | Asunto: {}\n{}", para, asunto, cuerpo);
            return false;
        }
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.warn("No hay JavaMailSender configurado; revisa spring.mail.* en application.properties");
            return false;
        }
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom("VORTEX <" + remitente + ">");
            mensaje.setTo(para);
            mensaje.setSubject(asunto);
            mensaje.setText(cuerpo);
            sender.send(mensaje);
            log.info("Correo enviado a {}: {}", para, asunto);
            return true;
        } catch (RuntimeException e) {
            log.error("No se pudo enviar el correo a {}: {}", para, e.getMessage());
            return false;
        }
    }

    /** Envio por la API HTTPS de Brevo (POST https://api.brevo.com/v3/smtp/email). */
    private boolean enviarConBrevo(String para, String asunto, String cuerpo) {
        String json = "{\"sender\":{\"name\":\"VORTEX\",\"email\":" + json(remitente) + "},"
                + "\"to\":[{\"email\":" + json(para) + "}],"
                + "\"subject\":" + json(asunto) + ","
                + "\"textContent\":" + json(cuerpo) + "}";
        try {
            HttpRequest peticion = HttpRequest.newBuilder(URI.create("https://api.brevo.com/v3/smtp/email"))
                    .timeout(Duration.ofSeconds(15))
                    .header("api-key", claveBrevo)
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            HttpResponse<String> respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() / 100 == 2) {
                log.info("Correo enviado (Brevo) a {}: {}", para, asunto);
                return true;
            }
            log.error("Brevo rechazó el correo a {} (HTTP {}): {}", para, respuesta.statusCode(), respuesta.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Envío a {} interrumpido", para);
        } catch (Exception e) {
            log.error("No se pudo enviar el correo a {} con Brevo: {}", para, e.getMessage());
        }
        return false;
    }

    /** Convierte un texto en un string JSON con sus caracteres escapados. */
    static String json(String texto) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : (texto == null ? "" : texto).toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }
}
