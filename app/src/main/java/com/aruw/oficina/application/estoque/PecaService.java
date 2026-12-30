package com.aruw.oficina.application.estoque;

import com.aruw.oficina.application.estoque.port.in.GerenciarEstoqueUseCase;
import com.aruw.oficina.application.estoque.port.out.MovimentacaoEstoqueRepository;
import com.aruw.oficina.application.estoque.port.out.PecaRepository;
import com.aruw.oficina.application.ordemservico.port.out.OrdemServicoRepository;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.shared.SomenteLeitura;
import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;
import com.aruw.oficina.domain.estoque.Peca;
import com.aruw.oficina.domain.shared.DomainException;

import java.util.UUID;

@CasoDeUso
public class PecaService implements GerenciarEstoqueUseCase {

    private final PecaRepository pecas;
    private final MovimentacaoEstoqueRepository movimentacoes;
    private final OrdemServicoRepository ordens;

    public PecaService(PecaRepository pecas, MovimentacaoEstoqueRepository movimentacoes,
                       OrdemServicoRepository ordens) {
        this.pecas = pecas;
        this.movimentacoes = movimentacoes;
        this.ordens = ordens;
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
    public Pagina<Peca> listar(boolean somenteAbaixoDoMinimo, int pagina, int tamanho) {
        return somenteAbaixoDoMinimo ? pecas.listarAbaixoDoMinimo(pagina, tamanho) : pecas.listar(pagina, tamanho);
    }

    @Override
    @SomenteLeitura
    public Pagina<MovimentacaoEstoque> movimentacoes(UUID pecaId, int pagina, int tamanho) {
        pecas.obter(pecaId);
        return movimentacoes.listarPorPeca(pecaId, pagina, tamanho);
    }

    @Override
    public void remover(UUID id) {
        Peca peca = pecas.obter(id);
        if (ordens.existsEmAndamentoComPeca(id)) {
            throw new DomainException("Peça/insumo está em ordens de serviço em andamento e não pode ser removido");
        }
        pecas.delete(peca);
    }
}
