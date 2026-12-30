package com.aruw.oficina.application.estoque.port.out;

import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;

import java.util.UUID;

public interface MovimentacaoEstoqueRepository {

    MovimentacaoEstoque save(MovimentacaoEstoque movimentacao);

    /** Das mais recentes para as mais antigas. */
    Pagina<MovimentacaoEstoque> listarPorPeca(UUID pecaId, int pagina, int tamanho);
}
