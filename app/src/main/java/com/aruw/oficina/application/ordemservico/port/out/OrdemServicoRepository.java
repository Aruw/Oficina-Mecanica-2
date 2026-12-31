package com.aruw.oficina.application.ordemservico.port.out;

import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface OrdemServicoRepository {

    OrdemServico save(OrdemServico ordemServico);

    Optional<OrdemServico> findById(UUID id);

    Pagina<OrdemServico> listarPorOrdemDeAtendimento(Collection<StatusOrdemServico> status, int pagina, int tamanho);

    boolean existsByClienteId(UUID clienteId);

    boolean existsByVeiculoId(UUID veiculoId);

    boolean existsEmAndamentoComPeca(UUID pecaId);

    default OrdemServico obter(UUID id) {
        return findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Ordem de serviço", id));
    }
}
