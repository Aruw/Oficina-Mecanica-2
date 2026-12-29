package com.aruw.oficina.application.ordemservico.port.in;

import com.aruw.oficina.application.ordemservico.DecisaoExternaCommand;
import com.aruw.oficina.application.ordemservico.OrdemServicoDetalhe;
import com.aruw.oficina.application.ordemservico.ResultadoDecisaoExterna;

import java.util.UUID;

public interface DecidirOrcamentoUseCase {

    OrdemServicoDetalhe aprovarPelaOficina(UUID osId);

    OrdemServicoDetalhe rejeitarPelaOficina(UUID osId, String motivo);

    OrdemServicoDetalhe aprovarPeloCliente(UUID osId, String documento);

    OrdemServicoDetalhe rejeitarPeloCliente(UUID osId, String documento, String motivo);

    ResultadoDecisaoExterna registrarDecisaoExterna(DecisaoExternaCommand comando);
}
