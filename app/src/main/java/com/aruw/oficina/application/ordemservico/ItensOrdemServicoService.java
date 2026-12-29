package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.ordemservico.port.in.GerenciarItensOrdemServicoUseCase;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.domain.ordemservico.OrdemServico;

import java.util.UUID;
import java.util.function.Consumer;

@CasoDeUso
public class ItensOrdemServicoService implements GerenciarItensOrdemServicoUseCase {

    private final OrdensDeServico ordens;
    private final InclusaoItens inclusaoItens;
    private final MontadorDetalhe montador;

    public ItensOrdemServicoService(OrdensDeServico ordens, InclusaoItens inclusaoItens, MontadorDetalhe montador) {
        this.ordens = ordens;
        this.inclusaoItens = inclusaoItens;
        this.montador = montador;
    }

    @Override
    public OrdemServicoDetalhe adicionarServico(UUID osId, UUID servicoId, int quantidade) {
        return alterar(osId, os -> inclusaoItens.incluirServico(os, servicoId, quantidade));
    }

    @Override
    public OrdemServicoDetalhe removerServico(UUID osId, UUID itemId) {
        return alterar(osId, os -> os.removerItemServico(itemId));
    }

    @Override
    public OrdemServicoDetalhe adicionarPeca(UUID osId, UUID pecaId, int quantidade) {
        return alterar(osId, os -> inclusaoItens.incluirPeca(os, pecaId, quantidade));
    }

    @Override
    public OrdemServicoDetalhe removerPeca(UUID osId, UUID itemId) {
        return alterar(osId, os -> os.removerItemPeca(itemId));
    }

    private OrdemServicoDetalhe alterar(UUID osId, Consumer<OrdemServico> alteracao) {
        OrdemServico os = ordens.obter(osId);
        alteracao.accept(os);
        return montador.detalhar(ordens.salvar(os));
    }
}
