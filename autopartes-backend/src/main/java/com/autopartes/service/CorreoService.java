package com.autopartes.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class CorreoService {
    private final JavaMailSender sender;
    private final String remitente;

    public CorreoService(JavaMailSender sender, @Value("${app.mail.from:}") String remitente) {
        this.sender = sender;
        this.remitente = remitente;
    }

    public void enviar(String destinatario, String asunto, String contenido) {
        if (remitente.isBlank()) {
            throw new IllegalStateException("Configura MAIL_FROM con un remitente verificado en Brevo");
        }
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(destinatario);
        mensaje.setSubject(asunto);
        mensaje.setText(contenido);
        sender.send(mensaje);
    }
}
