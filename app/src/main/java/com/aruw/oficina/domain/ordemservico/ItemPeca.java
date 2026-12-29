package com.aruw.oficina.domain.ordemservico;

import com.aruw.oficina.domain.estoque.TipoItemEstoque;
import com.aruw.oficina.domain.shared.DomainException;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemPeca(UUID id, UUID pecaId, String nome, TipoItemEstoque tipo, BigDecimal precoUnitario,
                       int quantidade) {

    public ItemPeca {
        if (quantidade <= 0) {
            throw new DomainException("Quantidade da peça/insumo deve ser maior que zero");
        }
    }

    static ItemPeca novo(UUID pecaId, String nome, TipoItemEstoque tipo, BigDecimal precoUnitario, int quantidade) {
        return new ItemPeca(UUID.randomUUID(), pecaId, nome, tipo, precoUnitario, quantidade);
    }

    public BigDecimal subtotal() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade));
    }
}
