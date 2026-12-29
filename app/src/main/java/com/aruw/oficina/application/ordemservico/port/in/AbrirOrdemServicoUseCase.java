package com.aruw.oficina.application.ordemservico.port.in;

import com.aruw.oficina.application.ordemservico.AbrirOrdemServicoCommand;
import com.aruw.oficina.application.ordemservico.OrdemServicoDetalhe;

public interface AbrirOrdemServicoUseCase {

    OrdemServicoDetalhe abrir(AbrirOrdemServicoCommand comando);
}
