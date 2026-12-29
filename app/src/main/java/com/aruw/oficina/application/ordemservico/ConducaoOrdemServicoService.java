package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.ordemservico.port.in.ConduzirOrdemServicoUseCase;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.domain.ordemservico.OrdemServico;

import java.util.UUID;
import java.util.function.Consumer;

@CasoDeUso
public class ConducaoOrdemServicoService implements ConduzirOrdemServicoUseCase {

    private final OrdensDeServico ordens;
    private final MontadorDetalhe montador;

    public ConducaoOrdemServicoService(OrdensDeServico ordens, MontadorDetalhe montador) {
        this.ordens = ordens;
        this.montador = montador;
    }

    @Override
    public OrdemServicoDetalhe iniciarDiagnostico(UUID osId) {
        return transitar(osId, OrdemServico::iniciarDiagnostico);
    }

    @Override
    public OrdemServicoDetalhe gerarOrcamento(UUID osId) {
        return transitar(osId, OrdemServico::gerarOrcamento);
    }

    @Override
    public OrdemServicoDetalhe finalizar(UUID osId) {
        return transitar(osId, OrdemServico::finalizar);
    }

    @Override
    public OrdemServicoDetalhe entregar(UUID osId) {
        return transitar(osId, OrdemServico::entregar);
    }

    private OrdemServicoDetalhe transitar(UUID osId, Consumer<OrdemServico> transicao) {
        OrdemServico os = ordens.obter(osId);
        transicao.accept(os);
        return montador.detalhar(ordens.salvar(os));
    }
}
