package com.aruw.oficina.application.estoque;

import com.aruw.oficina.application.estoque.port.in.GerenciarEstoqueUseCase;
import com.aruw.oficina.application.estoque.port.out.MovimentacaoEstoqueRepository;
import com.aruw.oficina.application.estoque.port.out.PecaRepository;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.application.shared.SomenteLeitura;
import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;
import com.aruw.oficina.domain.estoque.Peca;
import com.aruw.oficina.domain.shared.DomainException;

import java.util.List;
import java.util.UUID;

@CasoDeUso
public class PecaService implements GerenciarEstoqueUseCase {

    private final PecaRepository pecas;
    private final MovimentacaoEstoqueRepository movimentacoes;

    public PecaService(PecaRepository pecas, MovimentacaoEstoqueRepository movimentacoes) {
        this.pecas = pecas;
        this.movimentacoes = movimentacoes;
    }

    @Override
    public Peca criar(PecaCommand comando) {
        if (comando.codigo() != null && pecas.existsByCodigo(Peca.normalizarCodigo(comando.codigo()))) {
            throw new DomainException("Já existe peça/insumo com o código " + comando.codigo());
        }
        Peca peca = pecas.save(new Peca(comando.codigo(), comando.nome(), comando.descricao(), comando.tipo(),
                comando.precoUnitario(), comando.quantidadeEstoque(), comando.estoqueMinimo()));
        if (comando.quantidadeEstoque() > 0) {
            movimentacoes.save(MovimentacaoEstoque.entrada(peca.getId(), comando.quantidadeEstoque(), "Saldo inicial"));
        }
        return peca;
    }

    @Override
    public Peca atualizar(UUID id, PecaCommand comando) {
        Peca peca = pecas.obter(id);
        peca.atualizar(comando.nome(), comando.descricao(), comando.tipo(), comando.precoUnitario(),
                comando.estoqueMinimo());
        return pecas.save(peca);
    }

    @Override
    public Peca registrarEntrada(UUID id, int quantidade, String motivo) {
        Peca peca = pecas.obter(id);
        peca.darEntrada(quantidade);
        movimentacoes.save(MovimentacaoEstoque.entrada(id, quantidade, motivo));
        return pecas.save(peca);
    }

    @Override
    @SomenteLeitura
    public Peca buscar(UUID id) {
        return pecas.obter(id);
    }

    @Override
    @SomenteLeitura
    public List<Peca> listar(boolean somenteAbaixoDoMinimo) {
        List<Peca> todas = pecas.findAll();
        return somenteAbaixoDoMinimo ? todas.stream().filter(Peca::abaixoDoMinimo).toList() : todas;
    }

    @Override
    @SomenteLeitura
    public List<MovimentacaoEstoque> movimentacoes(UUID pecaId) {
        pecas.obter(pecaId);
        return movimentacoes.findByPecaIdOrderByDataHoraDesc(pecaId);
    }

    @Override
    public void remover(UUID id) {
        pecas.delete(pecas.obter(id));
    }
}
