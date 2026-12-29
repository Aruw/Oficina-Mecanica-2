package com.aruw.oficina.adapter.out.persistence.entity;

import com.aruw.oficina.domain.ordemservico.CanalDecisao;
import com.aruw.oficina.domain.ordemservico.Orcamento;
import com.aruw.oficina.domain.ordemservico.SituacaoOrcamento;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.math.BigDecimal;
import java.time.Instant;

@Embeddable
public class OrcamentoEmbeddable {

    @Column(name = "orcamento_valor_servicos", precision = 12, scale = 2)
    private BigDecimal valorServicos;

    @Column(name = "orcamento_valor_pecas", precision = 12, scale = 2)
    private BigDecimal valorPecas;

    @Column(name = "orcamento_valor_total", precision = 12, scale = 2)
    private BigDecimal valorTotal;

    @Column(name = "orcamento_gerado_em")
    private Instant geradoEm;

    @Enumerated(EnumType.STRING)
    @Column(name = "orcamento_situacao", length = 10)
    private SituacaoOrcamento situacao;

    @Column(name = "orcamento_decidido_em")
    private Instant decididoEm;

    @Column(name = "orcamento_observacao", length = 500)
    private String observacao;

    @Enumerated(EnumType.STRING)
    @Column(name = "orcamento_canal_decisao", length = 20)
    private CanalDecisao canalDecisao;

    protected OrcamentoEmbeddable() {
    }

    public static OrcamentoEmbeddable de(Orcamento o) {
        OrcamentoEmbeddable e = new OrcamentoEmbeddable();
        e.valorServicos = o.valorServicos();
        e.valorPecas = o.valorPecas();
        e.valorTotal = o.valorTotal();
        e.geradoEm = o.geradoEm();
        e.situacao = o.situacao();
        e.decididoEm = o.decididoEm();
        e.observacao = o.observacao();
        e.canalDecisao = o.canalDecisao();
        return e;
    }

    public Orcamento paraDominio() {
        return new Orcamento(valorServicos, valorPecas, valorTotal, geradoEm, situacao, decididoEm, observacao,
                canalDecisao);
    }
}
