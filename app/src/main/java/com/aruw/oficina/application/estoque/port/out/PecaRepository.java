package com.aruw.oficina.application.estoque.port.out;

import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.domain.estoque.Peca;

import java.util.Optional;
import java.util.UUID;

public interface PecaRepository {

    Peca save(Peca peca);

    Optional<Peca> findById(UUID id);

    /** Reserva a peça para esta transação: outras baixas do mesmo item esperam o término dela. */
    Optional<Peca> findByIdParaBaixa(UUID id);

    boolean existsByCodigo(String codigo);

    Pagina<Peca> listar(int pagina, int tamanho);

    Pagina<Peca> listarAbaixoDoMinimo(int pagina, int tamanho);

    void delete(Peca peca);

    default Peca obter(UUID id) {
        return findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Peça/insumo", id));
    }

    default Peca obterParaBaixa(UUID id) {
        return findByIdParaBaixa(id).orElseThrow(() -> new RecursoNaoEncontradoException("Peça/insumo", id));
    }
}
