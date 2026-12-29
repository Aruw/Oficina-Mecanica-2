package com.aruw.oficina.adapter.out.notificacao;

import com.aruw.oficina.application.ordemservico.port.out.NotificadorCliente;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration
@EnableConfigurationProperties(NotificacaoProperties.class)
public class NotificacaoConfig {

    @Bean
    @ConditionalOnProperty(prefix = "app.notificacao", name = "email-habilitado", havingValue = "true")
    NotificadorCliente emailNotificadorCliente(JavaMailSender mailSender, NotificacaoProperties properties) {
        return new EmailNotificadorCliente(mailSender, properties);
    }

    @Bean
    @ConditionalOnProperty(prefix = "app.notificacao", name = "email-habilitado", havingValue = "false",
            matchIfMissing = true)
    NotificadorCliente logNotificadorCliente() {
        return new LogNotificadorCliente();
    }
}
