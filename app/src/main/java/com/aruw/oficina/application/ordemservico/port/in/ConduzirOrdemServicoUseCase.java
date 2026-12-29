package com.aruw.oficina.application.ordemservico.port.in;

import com.aruw.oficina.application.ordemservico.OrdemServicoDetalhe;

import java.util.UUID;

public interface ConduzirOrdemServicoUseCase {

    OrdemServicoDetalhe iniciarDiagnostico(UUID osId);

    OrdemServicoDetalhe gerarOrcamento(UUID osId);

    OrdemServicoDetalhe finalizar(UUID osId);

    OrdemServicoDetalhe entregar(UUID osId);
}
