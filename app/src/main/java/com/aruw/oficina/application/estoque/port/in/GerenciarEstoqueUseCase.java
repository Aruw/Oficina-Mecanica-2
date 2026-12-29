package com.aruw.oficina.application.estoque.port.in;

import com.aruw.oficina.application.estoque.PecaCommand;
import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;
import com.aruw.oficina.domain.estoque.Peca;

import java.util.List;
import java.util.UUID;

public interface GerenciarEstoqueUseCase {

    Peca criar(PecaCommand comando);

    Peca atualizar(UUID id, PecaCommand comando);

    Peca registrarEntrada(UUID id, int quantidade, String motivo);

    Peca buscar(UUID id);

    List<Peca> listar(boolean somenteAbaixoDoMinimo);

    List<MovimentacaoEstoque> movimentacoes(UUID pecaId);

    void remover(UUID id);
}
