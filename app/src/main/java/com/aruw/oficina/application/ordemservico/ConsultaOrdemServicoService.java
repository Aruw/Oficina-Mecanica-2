package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.ordemservico.port.in.ConsultarOrdemServicoUseCase;
import com.aruw.oficina.application.ordemservico.port.out.OrdemServicoRepository;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.application.shared.SomenteLeitura;
import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@CasoDeUso
public class ConsultaOrdemServicoService implements ConsultarOrdemServicoUseCase {

    private final OrdemServicoRepository repositorio;
    private final OrdensDeServico ordens;
    private final MontadorDetalhe montador;

    public ConsultaOrdemServicoService(OrdemServicoRepository repositorio, OrdensDeServico ordens,
                                       MontadorDetalhe montador) {
        this.repositorio = repositorio;
        this.ordens = ordens;
        this.montador = montador;
    }

    @Override
    @SomenteLeitura
    public OrdemServicoDetalhe detalhar(UUID id) {
        return montador.detalhar(ordens.obter(id));
    }

    @Override
    @SomenteLeitura
    public SituacaoOrdemServico consultarStatus(UUID id) {
        return SituacaoOrdemServico.de(ordens.obter(id));
    }

    @Override
    @SomenteLeitura
    public List<OrdemServicoResumo> listarFilaDeAtendimento(StatusOrdemServico status) {
        if (status != null && !status.isEmAndamento()) {
            return List.of();
        }
        Set<StatusOrdemServico> filtro = status == null ? StatusOrdemServico.emAndamento() : Set.of(status);
        return repositorio.findByStatusIn(filtro).stream()
                .sorted(OrdemServico.ORDEM_DE_ATENDIMENTO)
                .map(OrdemServicoResumo::de)
                .toList();
    }

    @Override
    @SomenteLeitura
    public OrdemServicoDetalhe detalharParaCliente(UUID id, String documento) {
        return montador.detalhar(ordens.obterDoTitular(id, documento));
    }

    @Override
    @SomenteLeitura
    public SituacaoOrdemServico consultarStatusParaCliente(UUID id, String documento) {
        return SituacaoOrdemServico.de(ordens.obterDoTitular(id, documento));
    }
}
