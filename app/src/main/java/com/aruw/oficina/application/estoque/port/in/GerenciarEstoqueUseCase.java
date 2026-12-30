package com.aruw.oficina.application.estoque.port.in;

import com.aruw.oficina.application.estoque.PecaCommand;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;
import com.aruw.oficina.domain.estoque.Peca;

import java.util.UUID;

public interface GerenciarEstoqueUseCase {

    Peca criar(PecaCommand comando);

    Peca atualizar(UUID id, PecaCommand comando);

    Peca registrarEntrada(UUID id, int quantidade, String motivo);

    Peca buscar(UUID id);

    Pagina<Peca> listar(boolean somenteAbaixoDoMinimo, int pagina, int tamanho);

    Pagina<MovimentacaoEstoque> movimentacoes(UUID pecaId, int pagina, int tamanho);

    void remover(UUID id);
}
