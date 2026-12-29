package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;

import java.math.BigDecimal;
import java.util.UUID;

public record NotificacaoStatus(UUID ordemServicoId, String nomeCliente, String email, String placa,
                                StatusOrdemServico status, BigDecimal valorOrcamento) {

    public String statusDescricao() {
        return status.getDescricao();
    }

    public boolean aguardaAprovacao() {
        return status == StatusOrdemServico.AGUARDANDO_APROVACAO;
    }
}
