package com.aruw.oficina.adapter.out.persistence.entity;

import com.aruw.oficina.domain.ordemservico.ItemServico;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "os_itens_servico")
public class ItemServicoEntity {

    @Id
    private UUID id;

    @Column(name = "servico_id", nullable = false)
    private UUID servicoId;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(name = "preco_unitario", nullable = false, precision = 12, scale = 2)
    private BigDecimal precoUnitario;

    @Column(nullable = false)
    private int quantidade;

    protected ItemServicoEntity() {
    }

    public static ItemServicoEntity de(ItemServico item) {
        ItemServicoEntity e = new ItemServicoEntity();
        e.id = item.id();
        e.servicoId = item.servicoId();
        e.nome = item.nome();
        e.precoUnitario = item.precoUnitario();
        e.quantidade = item.quantidade();
        return e;
    }

    public ItemServico paraDominio() {
        return new ItemServico(id, servicoId, nome, precoUnitario, quantidade);
    }

    public UUID getId() {
        return id;
    }
}
