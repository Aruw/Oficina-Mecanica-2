package com.aruw.oficina.domain.ordemservico;

import com.aruw.oficina.domain.shared.DomainException;

import java.math.BigDecimal;
import java.util.UUID;

public record ItemServico(UUID id, UUID servicoId, String nome, BigDecimal precoUnitario, int quantidade) {

    public ItemServico {
        if (quantidade <= 0) {
            throw new DomainException("Quantidade do serviço deve ser maior que zero");
        }
    }

    static ItemServico novo(UUID servicoId, String nome, BigDecimal precoUnitario, int quantidade) {
        return new ItemServico(UUID.randomUUID(), servicoId, nome, precoUnitario, quantidade);
    }

    public BigDecimal subtotal() {
        return precoUnitario.multiply(BigDecimal.valueOf(quantidade));
    }
}
