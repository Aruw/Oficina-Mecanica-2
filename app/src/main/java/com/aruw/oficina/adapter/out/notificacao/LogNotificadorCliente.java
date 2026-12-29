package com.aruw.oficina.adapter.out.notificacao;

import com.aruw.oficina.application.ordemservico.NotificacaoStatus;
import com.aruw.oficina.application.ordemservico.port.out.NotificadorCliente;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LogNotificadorCliente implements NotificadorCliente {

    private static final Logger log = LoggerFactory.getLogger(LogNotificadorCliente.class);

    @Override
    public void notificar(NotificacaoStatus notificacao) {
        log.info("[OS {}] (e-mail desabilitado) aviso de status '{}' para {}", notificacao.ordemServicoId(),
                notificacao.statusDescricao(), notificacao.email());
    }
}
