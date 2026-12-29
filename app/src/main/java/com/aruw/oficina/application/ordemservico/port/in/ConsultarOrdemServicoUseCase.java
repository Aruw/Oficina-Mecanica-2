package com.aruw.oficina.application.ordemservico.port.in;

import com.aruw.oficina.application.ordemservico.OrdemServicoDetalhe;
import com.aruw.oficina.application.ordemservico.OrdemServicoResumo;
import com.aruw.oficina.application.ordemservico.SituacaoOrdemServico;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;

import java.util.List;
import java.util.UUID;

public interface ConsultarOrdemServicoUseCase {

    OrdemServicoDetalhe detalhar(UUID id);

    SituacaoOrdemServico consultarStatus(UUID id);

    List<OrdemServicoResumo> listarFilaDeAtendimento(StatusOrdemServico status);

    OrdemServicoDetalhe detalharParaCliente(UUID id, String documento);

    SituacaoOrdemServico consultarStatusParaCliente(UUID id, String documento);
}
