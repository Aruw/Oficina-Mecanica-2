package com.aruw.oficina.adapter.out.notificacao;

import com.aruw.oficina.application.ordemservico.NotificacaoStatus;
import com.aruw.oficina.application.ordemservico.port.out.NotificadorCliente;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

public class EmailNotificadorCliente implements NotificadorCliente {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificadorCliente.class);

    private final JavaMailSender mailSender;
    private final NotificacaoProperties properties;

    public EmailNotificadorCliente(JavaMailSender mailSender, NotificacaoProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public void notificar(NotificacaoStatus notificacao) {
        SimpleMailMessage mensagem = new SimpleMailMessage();
        mensagem.setFrom(properties.remetente());
        mensagem.setTo(notificacao.email());
        mensagem.setSubject(MensagemStatus.assunto(notificacao));
        mensagem.setText(MensagemStatus.corpo(notificacao, properties.urlPublica()));
        try {
            mailSender.send(mensagem);
            log.info("[OS {}] E-mail de status '{}' enviado ao cliente", notificacao.ordemServicoId(),
                    notificacao.statusDescricao());
        } catch (MailException e) {
            log.warn("[OS {}] Falha ao enviar e-mail de status: {}", notificacao.ordemServicoId(), e.getMessage());
        }
    }
}
