package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.catalogo.port.out.ServicoRepository;
import com.aruw.oficina.application.estoque.port.out.PecaRepository;
import com.aruw.oficina.application.shared.ComponenteDeAplicacao;
import com.aruw.oficina.domain.catalogo.Servico;
import com.aruw.oficina.domain.estoque.EstoqueInsuficienteException;
import com.aruw.oficina.domain.estoque.Peca;
import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.shared.DomainException;

import java.util.UUID;

@ComponenteDeAplicacao
public class InclusaoItens {

    private final ServicoRepository servicos;
    private final PecaRepository pecas;

    public InclusaoItens(ServicoRepository servicos, PecaRepository pecas) {
        this.servicos = servicos;
        this.pecas = pecas;
    }

    public void incluirServico(OrdemServico os, UUID servicoId, int quantidade) {
        Servico servico = servicos.obter(servicoId);
        if (!servico.isAtivo()) {
            throw new DomainException("Serviço " + servico.getNome() + " está inativo");
        }
        os.adicionarServico(servico.getId(), servico.getNome(), servico.getPreco(), quantidade);
    }

    public void incluirPeca(OrdemServico os, UUID pecaId, int quantidade) {
        Peca peca = pecas.obter(pecaId);
        long totalNaOs = os.quantidadeDaPeca(pecaId) + quantidade;
        if (!peca.possuiDisponivel(totalNaOs)) {
            throw new EstoqueInsuficienteException(peca.getCodigo(), peca.getQuantidadeEstoque(), totalNaOs);
        }
        os.adicionarPeca(peca.getId(), peca.getNome(), peca.getTipo(), peca.getPrecoUnitario(), quantidade);
    }
}
