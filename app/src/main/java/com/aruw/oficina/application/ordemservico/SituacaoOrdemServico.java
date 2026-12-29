package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SituacaoOrdemServico(UUID id, StatusOrdemServico status, String statusDescricao, Instant atualizadoEm,
                                   List<OrdemServicoDetalhe.HistoricoView> historico) {

    public static SituacaoOrdemServico de(OrdemServico os) {
        return new SituacaoOrdemServico(os.getId(), os.getStatus(), os.getStatus().getDescricao(),
                os.ultimaAtualizacao(),
                os.getHistorico().stream()
                        .map(h -> new OrdemServicoDetalhe.HistoricoView(h.status(), h.status().getDescricao(), h.dataHora()))
                        .toList());
    }
}
