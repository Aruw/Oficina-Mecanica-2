package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record OrdemServicoResumo(UUID id, StatusOrdemServico status, String statusDescricao, UUID clienteId,
                                 UUID veiculoId, String descricaoProblema, BigDecimal valorEstimado,
                                 Instant criadaEm, Instant atualizadaEm) {

    public static OrdemServicoResumo de(OrdemServico os) {
        return new OrdemServicoResumo(os.getId(), os.getStatus(), os.getStatus().getDescricao(), os.getClienteId(),
                os.getVeiculoId(), os.getDescricaoProblema(), os.calcularValorTotal(), os.getCriadaEm(),
                os.ultimaAtualizacao());
    }
}
