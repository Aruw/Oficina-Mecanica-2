package com.aruw.oficina.adapter.out.notificacao;

import com.aruw.oficina.application.ordemservico.port.in.NotificarClienteUseCase;
import com.aruw.oficina.domain.ordemservico.evento.OrdemServicoAberta;
import com.aruw.oficina.domain.ordemservico.evento.StatusOrdemServicoAlterado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.UUID;

@Component
public class NotificacaoStatusListener {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoStatusListener.class);

    private final NotificarClienteUseCase notificarCliente;

    public NotificacaoStatusListener(NotificarClienteUseCase notificarCliente) {
        this.notificarCliente = notificarCliente;
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void aoAbrir(OrdemServicoAberta evento) {
        notificar(evento.ordemServicoId());
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void aoAlterarStatus(StatusOrdemServicoAlterado evento) {
        notificar(evento.ordemServicoId());
    }

    private void notificar(UUID osId) {
        try {
            notificarCliente.notificarStatusAtual(osId);
        } catch (RuntimeException e) {
            log.warn("[OS {}] Não foi possível notificar o cliente: {}", osId, e.getMessage());
        }
    }
}
