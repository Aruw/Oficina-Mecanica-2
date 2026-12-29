package com.aruw.oficina.application.catalogo.port.out;

import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.domain.catalogo.Servico;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServicoRepository {

    Servico save(Servico servico);

    Optional<Servico> findById(UUID id);

    List<Servico> findAll();

    void delete(Servico servico);

    default Servico obter(UUID id) {
        return findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Serviço", id));
    }
}
