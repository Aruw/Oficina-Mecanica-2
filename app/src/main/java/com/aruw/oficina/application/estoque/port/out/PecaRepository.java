package com.aruw.oficina.application.estoque.port.out;

import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.domain.estoque.Peca;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PecaRepository {

    Peca save(Peca peca);

    Optional<Peca> findById(UUID id);

    boolean existsByCodigo(String codigo);

    List<Peca> findAll();

    void delete(Peca peca);

    default Peca obter(UUID id) {
        return findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Peça/insumo", id));
    }
}
