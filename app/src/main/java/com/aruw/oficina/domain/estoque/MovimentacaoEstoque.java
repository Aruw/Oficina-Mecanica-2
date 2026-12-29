package com.aruw.oficina.domain.estoque;

import java.time.Instant;
import java.util.UUID;

public record MovimentacaoEstoque(UUID id, UUID pecaId, Tipo tipo, int quantidade, String motivo,
                                  UUID ordemServicoId, Instant dataHora) {

    public enum Tipo { ENTRADA, SAIDA }

    public static MovimentacaoEstoque entrada(UUID pecaId, int quantidade, String motivo) {
        return new MovimentacaoEstoque(UUID.randomUUID(), pecaId, Tipo.ENTRADA, quantidade, motivo, null, Instant.now());
    }

    public static MovimentacaoEstoque saidaPorOrdemServico(UUID pecaId, int quantidade, UUID ordemServicoId) {
        return new MovimentacaoEstoque(UUID.randomUUID(), pecaId, Tipo.SAIDA, quantidade,
                "Baixa por aprovação de orçamento", ordemServicoId, Instant.now());
    }
}
