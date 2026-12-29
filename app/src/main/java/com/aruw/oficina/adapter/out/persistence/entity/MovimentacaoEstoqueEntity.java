package com.aruw.oficina.adapter.out.persistence.entity;

import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "movimentacoes_estoque")
public class MovimentacaoEstoqueEntity {

    @Id
    private UUID id;

    @Column(name = "peca_id", nullable = false)
    private UUID pecaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private MovimentacaoEstoque.Tipo tipo;

    @Column(nullable = false)
    private int quantidade;

    @Column(length = 255)
    private String motivo;

    @Column(name = "ordem_servico_id")
    private UUID ordemServicoId;

    @Column(name = "data_hora", nullable = false)
    private Instant dataHora;

    protected MovimentacaoEstoqueEntity() {
    }

    public static MovimentacaoEstoqueEntity de(MovimentacaoEstoque m) {
        MovimentacaoEstoqueEntity e = new MovimentacaoEstoqueEntity();
        e.id = m.id();
        e.pecaId = m.pecaId();
        e.tipo = m.tipo();
        e.quantidade = m.quantidade();
        e.motivo = m.motivo();
        e.ordemServicoId = m.ordemServicoId();
        e.dataHora = m.dataHora();
        return e;
    }

    public MovimentacaoEstoque paraDominio() {
        return new MovimentacaoEstoque(id, pecaId, tipo, quantidade, motivo, ordemServicoId, dataHora);
    }
}
