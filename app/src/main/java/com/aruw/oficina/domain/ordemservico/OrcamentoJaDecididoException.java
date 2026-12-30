package com.aruw.oficina.domain.ordemservico;

public class OrcamentoJaDecididoException extends TransicaoStatusInvalidaException {

    public OrcamentoJaDecididoException(SituacaoOrcamento situacao) {
        super("O orçamento desta OS já foi " + situacao.name().toLowerCase());
    }
}
