package com.aruw.oficina.application.estoque.port.out;

import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;

import java.util.List;
import java.util.UUID;

public interface MovimentacaoEstoqueRepository {

    MovimentacaoEstoque save(MovimentacaoEstoque movimentacao);

    List<MovimentacaoEstoque> findByPecaIdOrderByDataHoraDesc(UUID pecaId);
}
