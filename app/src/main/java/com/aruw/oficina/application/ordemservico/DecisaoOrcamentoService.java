package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.estoque.BaixaEstoque;
import com.aruw.oficina.application.ordemservico.port.in.DecidirOrcamentoUseCase;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.domain.ordemservico.CanalDecisao;
import com.aruw.oficina.domain.ordemservico.OrdemServico;

import java.util.UUID;

@CasoDeUso
public class DecisaoOrcamentoService implements DecidirOrcamentoUseCase {

    private final OrdensDeServico ordens;
    private final BaixaEstoque baixaEstoque;
    private final MontadorDetalhe montador;

    public DecisaoOrcamentoService(OrdensDeServico ordens, BaixaEstoque baixaEstoque, MontadorDetalhe montador) {
        this.ordens = ordens;
        this.baixaEstoque = baixaEstoque;
        this.montador = montador;
    }

    @Override
    public OrdemServicoDetalhe aprovarPelaOficina(UUID osId) {
        OrdemServico os = ordens.obter(osId);
        aprovar(os, CanalDecisao.OFICINA);
        return montador.detalhar(ordens.salvar(os));
    }

    @Override
    public OrdemServicoDetalhe rejeitarPelaOficina(UUID osId, String motivo) {
        OrdemServico os = ordens.obter(osId);
        os.rejeitarOrcamento(motivo, CanalDecisao.OFICINA);
        return montador.detalhar(ordens.salvar(os));
    }

    @Override
    public OrdemServicoDetalhe aprovarPeloCliente(UUID osId, String documento) {
        OrdemServico os = ordens.obterDoTitular(osId, documento);
        aprovar(os, CanalDecisao.CLIENTE);
        return montador.detalhar(ordens.salvar(os));
    }

    @Override
    public OrdemServicoDetalhe rejeitarPeloCliente(UUID osId, String documento, String motivo) {
        OrdemServico os = ordens.obterDoTitular(osId, documento);
        os.rejeitarOrcamento(motivo, CanalDecisao.CLIENTE);
        return montador.detalhar(ordens.salvar(os));
    }

    @Override
    public ResultadoDecisaoExterna registrarDecisaoExterna(DecisaoExternaCommand comando) {
        OrdemServico os = ordens.obter(comando.ordemServicoId());
        if (os.orcamentoJaDecididoComo(comando.decisao().situacaoEquivalente())) {
            return new ResultadoDecisaoExterna(SituacaoOrdemServico.de(os), true);
        }
        if (comando.decisao() == DecisaoExternaCommand.Decisao.APROVADO) {
            aprovar(os, CanalDecisao.NOTIFICACAO_EXTERNA);
        } else {
            os.rejeitarOrcamento(comando.motivo(), CanalDecisao.NOTIFICACAO_EXTERNA);
        }
        return new ResultadoDecisaoExterna(SituacaoOrdemServico.de(ordens.salvar(os)), false);
    }

    private void aprovar(OrdemServico os, CanalDecisao canal) {
        os.aprovarOrcamento(canal);
        baixaEstoque.baixarItensDa(os);
    }
}
