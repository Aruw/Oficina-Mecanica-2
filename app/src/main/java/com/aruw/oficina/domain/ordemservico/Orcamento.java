package com.aruw.oficina.domain.ordemservico;

import com.aruw.oficina.domain.shared.DomainException;

import java.math.BigDecimal;
import java.time.Instant;

public record Orcamento(BigDecimal valorServicos, BigDecimal valorPecas, BigDecimal valorTotal, Instant geradoEm,
                        SituacaoOrcamento situacao, Instant decididoEm, String observacao,
                        CanalDecisao canalDecisao) {

    public static Orcamento gerar(BigDecimal valorServicos, BigDecimal valorPecas) {
        return new Orcamento(valorServicos, valorPecas, valorServicos.add(valorPecas), Instant.now(),
                SituacaoOrcamento.PENDENTE, null, null, null);
    }

    public Orcamento aprovar(CanalDecisao canal) {
        return decidir(SituacaoOrcamento.APROVADO, null, canal);
    }

    public Orcamento rejeitar(String motivo, CanalDecisao canal) {
        return decidir(SituacaoOrcamento.REJEITADO, motivo, canal);
    }

    private Orcamento decidir(SituacaoOrcamento decisao, String motivo, CanalDecisao canal) {
        if (situacao != SituacaoOrcamento.PENDENTE) {
            throw new DomainException("Orçamento já foi " + situacao.name().toLowerCase());
        }
        return new Orcamento(valorServicos, valorPecas, valorTotal, geradoEm, decisao, Instant.now(), motivo, canal);
    }

    public boolean isPendente() {
        return situacao == SituacaoOrcamento.PENDENTE;
    }
}
