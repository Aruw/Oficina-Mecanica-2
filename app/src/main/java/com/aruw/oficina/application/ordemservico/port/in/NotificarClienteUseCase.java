package com.aruw.oficina.application.ordemservico.port.in;

import java.util.UUID;

public interface NotificarClienteUseCase {

    void notificarStatusAtual(UUID osId);
}
