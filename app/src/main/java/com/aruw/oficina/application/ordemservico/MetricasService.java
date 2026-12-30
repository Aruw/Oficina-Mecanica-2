package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.ordemservico.port.in.ConsultarMetricasUseCase;
import com.aruw.oficina.application.ordemservico.port.out.MetricasRepository;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.application.shared.SomenteLeitura;

@CasoDeUso
public class MetricasService implements ConsultarMetricasUseCase {

    private final MetricasRepository metricas;

    public MetricasService(MetricasRepository metricas) {
        this.metricas = metricas;
    }

    @Override
    @SomenteLeitura
    public TempoMedioExecucao tempoMedioExecucao() {
        return metricas.calcularTempoMedioExecucao();
    }
}
