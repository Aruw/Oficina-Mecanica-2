package com.aruw.oficina.application.estoque;

import com.aruw.oficina.application.estoque.port.out.MovimentacaoEstoqueRepository;
import com.aruw.oficina.application.estoque.port.out.PecaRepository;
import com.aruw.oficina.application.shared.ComponenteDeAplicacao;
import com.aruw.oficina.application.shared.port.out.PublicadorEventos;
import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;
import com.aruw.oficina.domain.estoque.Peca;
import com.aruw.oficina.domain.ordemservico.ItemPeca;
import com.aruw.oficina.domain.ordemservico.OrdemServico;

import java.util.Comparator;

@ComponenteDeAplicacao
public class BaixaEstoque {

    private final PecaRepository pecas;
    private final MovimentacaoEstoqueRepository movimentacoes;
    private final PublicadorEventos eventos;

    public BaixaEstoque(PecaRepository pecas, MovimentacaoEstoqueRepository movimentacoes, PublicadorEventos eventos) {
        this.pecas = pecas;
        this.movimentacoes = movimentacoes;
        this.eventos = eventos;
    }

    public void baixarItensDa(OrdemServico os) {
        // Ordem fixa: duas OS com as mesmas peças nunca ficam esperando uma pela outra
        os.getItensPeca().stream()
                .sorted(Comparator.comparing(ItemPeca::pecaId))
                .forEach(item -> baixar(item, os));
    }

    private void baixar(ItemPeca item, OrdemServico os) {
        Peca peca = pecas.obterParaBaixa(item.pecaId());
        peca.darBaixa(item.quantidade());
        movimentacoes.save(MovimentacaoEstoque.saidaPorOrdemServico(peca.getId(), item.quantidade(), os.getId()));
        pecas.save(peca);
        eventos.publicar(peca);
    }
}
