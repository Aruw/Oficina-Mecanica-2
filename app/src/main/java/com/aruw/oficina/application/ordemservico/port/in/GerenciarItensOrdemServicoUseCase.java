package com.aruw.oficina.application.ordemservico.port.in;

import com.aruw.oficina.application.ordemservico.OrdemServicoDetalhe;

import java.util.UUID;

public interface GerenciarItensOrdemServicoUseCase {

    OrdemServicoDetalhe adicionarServico(UUID osId, UUID servicoId, int quantidade);

    OrdemServicoDetalhe removerServico(UUID osId, UUID itemId);

    OrdemServicoDetalhe adicionarPeca(UUID osId, UUID pecaId, int quantidade);

    OrdemServicoDetalhe removerPeca(UUID osId, UUID itemId);
}
