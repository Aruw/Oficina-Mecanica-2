package com.aruw.oficina.application.ordemservico.port.out;

import com.aruw.oficina.application.ordemservico.TempoMedioExecucao;

public interface MetricasRepository {

    /** Considera as OS executadas e finalizadas; as recusadas não têm início de execução. */
    TempoMedioExecucao calcularTempoMedioExecucao();
}
