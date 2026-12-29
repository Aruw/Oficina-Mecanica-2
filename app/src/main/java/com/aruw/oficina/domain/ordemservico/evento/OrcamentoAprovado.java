package com.aruw.oficina.domain.ordemservico.evento;

import com.aruw.oficina.domain.ordemservico.CanalDecisao;
import com.aruw.oficina.domain.shared.DomainEvent;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrcamentoAprovado(UUID ordemServicoId, UUID clienteId, BigDecimal valorTotal, CanalDecisao canal,
                                Instant ocorridoEm) implements DomainEvent {
}
