package com.aruw.oficina.adapter.out.persistence.entity;

import com.aruw.oficina.domain.ordemservico.MudancaStatus;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import java.time.Instant;

@Embeddable
public class MudancaStatusEmbeddable {

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private StatusOrdemServico status;

    @Column(name = "data_hora", nullable = false)
    private Instant dataHora;

    protected MudancaStatusEmbeddable() {
    }

    public static MudancaStatusEmbeddable de(MudancaStatus mudanca) {
        MudancaStatusEmbeddable e = new MudancaStatusEmbeddable();
        e.status = mudanca.status();
        e.dataHora = mudanca.dataHora();
        return e;
    }

    public MudancaStatus paraDominio() {
        return new MudancaStatus(status, dataHora);
    }
}
