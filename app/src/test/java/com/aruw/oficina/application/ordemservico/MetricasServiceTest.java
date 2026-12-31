package com.aruw.oficina.application.ordemservico;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class MetricasServiceTest {

    @Test
    void devolveAsMediasCalculadasPeloRepositorio() {
        TempoMedioExecucao calculado = new TempoMedioExecucao(2, 45.5, List.of());
        assertThat(new MetricasService(() -> calculado).tempoMedioExecucao()).isSameAs(calculado);
    }
}
