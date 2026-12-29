package com.aruw.oficina.domain.ordemservico;

import java.util.EnumSet;
import java.util.Set;

public enum StatusOrdemServico {

    RECEBIDA("Recebida", 4),
    EM_DIAGNOSTICO("Em diagnóstico", 3),
    AGUARDANDO_APROVACAO("Aguardando aprovação", 2),
    EM_EXECUCAO("Em execução", 1),
    FINALIZADA("Finalizada", 5),
    ENTREGUE("Entregue", 6);

    private final String descricao;
    private final int prioridade;

    StatusOrdemServico(String descricao, int prioridade) {
        this.descricao = descricao;
        this.prioridade = prioridade;
    }

    public String getDescricao() {
        return descricao;
    }

    public int prioridade() {
        return prioridade;
    }

    public static Set<StatusOrdemServico> emAndamento() {
        return EnumSet.of(RECEBIDA, EM_DIAGNOSTICO, AGUARDANDO_APROVACAO, EM_EXECUCAO);
    }

    public Set<StatusOrdemServico> proximosPermitidos() {
        return switch (this) {
            case RECEBIDA -> EnumSet.of(EM_DIAGNOSTICO);
            case EM_DIAGNOSTICO -> EnumSet.of(AGUARDANDO_APROVACAO);
            case AGUARDANDO_APROVACAO -> EnumSet.of(EM_EXECUCAO, FINALIZADA);
            case EM_EXECUCAO -> EnumSet.of(FINALIZADA);
            case FINALIZADA -> EnumSet.of(ENTREGUE);
            case ENTREGUE -> EnumSet.noneOf(StatusOrdemServico.class);
        };
    }

    public boolean podeTransitarPara(StatusOrdemServico destino) {
        return proximosPermitidos().contains(destino);
    }

    public boolean permiteAlterarItens() {
        return this == RECEBIDA || this == EM_DIAGNOSTICO;
    }

    public boolean isEmAndamento() {
        return emAndamento().contains(this);
    }
}
