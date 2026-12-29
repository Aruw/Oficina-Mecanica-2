package com.aruw.oficina.domain.ordemservico.evento;

import com.aruw.oficina.domain.ordemservico.CanalDecisao;
import com.aruw.oficina.domain.shared.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record OrcamentoRejeitado(UUID ordemServicoId, UUID clienteId, String motivo, CanalDecisao canal,
                                 Instant ocorridoEm) implements DomainEvent {
}
