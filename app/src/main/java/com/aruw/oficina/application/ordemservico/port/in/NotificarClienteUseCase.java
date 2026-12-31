package com.aruw.oficina.application.ordemservico.port.in;

import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;

import java.util.UUID;

public interface NotificarClienteUseCase {

    /** O status é o da mudança que gerou o aviso: quando ele é enviado, a OS já pode estar em outro. */
    void notificarStatus(UUID osId, StatusOrdemServico status);
}
