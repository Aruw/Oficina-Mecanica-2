package com.aruw.oficina.application.catalogo.port.out;

import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.domain.catalogo.Servico;

import java.util.Optional;
import java.util.UUID;

public interface ServicoRepository {

    Servico save(Servico servico);

    Optional<Servico> findById(UUID id);

    Pagina<Servico> listar(int pagina, int tamanho);

    void delete(Servico servico);

    default Servico obter(UUID id) {
        return findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Serviço", id));
    }
}
