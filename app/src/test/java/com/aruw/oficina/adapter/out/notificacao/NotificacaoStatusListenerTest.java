package com.aruw.oficina.adapter.out.notificacao;

import com.aruw.oficina.application.ordemservico.port.in.NotificarClienteUseCase;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import com.aruw.oficina.domain.ordemservico.evento.OrdemServicoAberta;
import com.aruw.oficina.domain.ordemservico.evento.StatusOrdemServicoAlterado;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class NotificacaoStatusListenerTest {

    private final NotificarClienteUseCase notificar = mock(NotificarClienteUseCase.class);
    private final NotificacaoStatusListener listener = new NotificacaoStatusListener(notificar);
    private final UUID os = UUID.randomUUID();
    private final UUID cliente = UUID.randomUUID();

    @Test
    void repassaOStatusDoEvento() {
        listener.aoAbrir(new OrdemServicoAberta(os, cliente, UUID.randomUUID(), Instant.now()));
        verify(notificar).notificarStatus(os, StatusOrdemServico.RECEBIDA);

        listener.aoAlterarStatus(mudancaPara(StatusOrdemServico.EM_EXECUCAO));
        verify(notificar).notificarStatus(os, StatusOrdemServico.EM_EXECUCAO);
    }

    @Test
    void falhaNoAvisoNaoSePropaga() {
        doThrow(new IllegalStateException("fora")).when(notificar).notificarStatus(any(), any());
        StatusOrdemServicoAlterado mudanca = mudancaPara(StatusOrdemServico.ENTREGUE);
        assertThatCode(() -> listener.aoAlterarStatus(mudanca)).doesNotThrowAnyException();
    }

    private StatusOrdemServicoAlterado mudancaPara(StatusOrdemServico novo) {
        return new StatusOrdemServicoAlterado(os, cliente, StatusOrdemServico.RECEBIDA, novo, Instant.now());
    }
}
