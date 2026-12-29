package com.aruw.oficina.adapter.out.persistence.entity;

import com.aruw.oficina.domain.estoque.TipoItemEstoque;
import com.aruw.oficina.domain.ordemservico.ItemPeca;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "os_itens_peca")
public class ItemPecaEntity {

    @Id
    private UUID id;

    @Column(name = "peca_id", nullable = false)
    private UUID pecaId;

    @Column(nullable = false, length = 120)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoItemEstoque tipo;

    @Column(name = "preco_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoUnitario;

    @Column(nullable = false)
    private int quantidade;

    protected ItemPecaEntity() {
    }

    public static ItemPecaEntity de(ItemPeca item) {
        ItemPecaEntity e = new ItemPecaEntity();
        e.id = item.id();
        e.pecaId = item.pecaId();
        e.nome = item.nome();
        e.tipo = item.tipo();
        e.precoUnitario = item.precoUnitario();
        e.quantidade = item.quantidade();
        return e;
    }

    public ItemPeca paraDominio() {
        return new ItemPeca(id, pecaId, nome, tipo, precoUnitario, quantidade);
    }

    public UUID getId() {
        return id;
    }
}
