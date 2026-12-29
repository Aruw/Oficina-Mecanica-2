package com.aruw.oficina.adapter.out.notificacao;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.notificacao")
public record NotificacaoProperties(boolean emailHabilitado, String remetente, String urlPublica) {

    public NotificacaoProperties {
        if (remetente == null || remetente.isBlank()) {
            remetente = "oficina@exemplo.com.br";
        }
        if (urlPublica == null || urlPublica.isBlank()) {
            urlPublica = "http://localhost:8080";
        }
    }
}
