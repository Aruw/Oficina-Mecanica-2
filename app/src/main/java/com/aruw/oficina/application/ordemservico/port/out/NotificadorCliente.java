package com.aruw.oficina.application.ordemservico.port.out;

import com.aruw.oficina.application.ordemservico.NotificacaoStatus;

public interface NotificadorCliente {

    void notificar(NotificacaoStatus notificacao);
}
