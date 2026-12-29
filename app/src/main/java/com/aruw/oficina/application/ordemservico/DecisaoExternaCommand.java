package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.domain.ordemservico.SituacaoOrcamento;

import java.util.UUID;

public record DecisaoExternaCommand(UUID ordemServicoId, Decisao decisao, String motivo) {

    public enum Decisao {
        APROVADO,
        RECUSADO;

        SituacaoOrcamento situacaoEquivalente() {
            return this == APROVADO ? SituacaoOrcamento.APROVADO : SituacaoOrcamento.REJEITADO;
        }
    }
}
