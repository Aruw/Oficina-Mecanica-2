package com.aruw.oficina.adapter.out.persistence;

import com.aruw.oficina.adapter.out.persistence.jpa.OrdemServicoJpaRepository;
import com.aruw.oficina.application.ordemservico.TempoMedioExecucao;
import com.aruw.oficina.application.ordemservico.port.out.MetricasRepository;
import org.springframework.stereotype.Component;

/** As médias são calculadas pelo banco: o custo em memória não cresce com o número de OS. */
@Component
public class MetricasPersistenceAdapter implements MetricasRepository {

    private static final double SEGUNDOS_POR_MINUTO = 60;

    private final OrdemServicoJpaRepository jpa;

    public MetricasPersistenceAdapter(OrdemServicoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public TempoMedioExecucao calcularTempoMedioExecucao() {
        OrdemServicoJpaRepository.MediaGeral geral = jpa.calcularMediaGeral();
        Double mediaGeral = geral.getMediaSegundos() == null ? null : geral.getMediaSegundos() / SEGUNDOS_POR_MINUTO;
        return new TempoMedioExecucao(geral.getOrdens(), mediaGeral, jpa.calcularMediaPorServico().stream()
                .map(s -> new TempoMedioExecucao.PorServico(s.getServicoId(), s.getNome(), s.getOrdens(),
                        s.getMediaSegundos() / SEGUNDOS_POR_MINUTO, s.getTempoEstimadoMinutos()))
                .toList());
    }
}
