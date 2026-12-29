package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.catalogo.port.out.ServicoRepository;
import com.aruw.oficina.application.ordemservico.port.in.ConsultarMetricasUseCase;
import com.aruw.oficina.application.ordemservico.port.out.OrdemServicoRepository;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.application.shared.SomenteLeitura;
import com.aruw.oficina.domain.catalogo.Servico;
import com.aruw.oficina.domain.ordemservico.ItemServico;
import com.aruw.oficina.domain.ordemservico.OrdemServico;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@CasoDeUso
public class MetricasService implements ConsultarMetricasUseCase {

    private final OrdemServicoRepository ordens;
    private final ServicoRepository servicos;

    public MetricasService(OrdemServicoRepository ordens, ServicoRepository servicos) {
        this.ordens = ordens;
        this.servicos = servicos;
    }

    @Override
    @SomenteLeitura
    public TempoMedioExecucao tempoMedioExecucao() {
        List<OrdemServico> executadas = ordens.findExecutadas();
        if (executadas.isEmpty()) {
            return new TempoMedioExecucao(0, null, List.of());
        }
        double mediaGeral = executadas.stream().mapToLong(MetricasService::minutos).average().orElse(0);
        return new TempoMedioExecucao(executadas.size(), mediaGeral, mediaPorServico(executadas));
    }

    private List<TempoMedioExecucao.PorServico> mediaPorServico(List<OrdemServico> executadas) {
        Map<UUID, List<Long>> temposPorServico = new LinkedHashMap<>();
        Map<UUID, String> nomes = new LinkedHashMap<>();
        for (OrdemServico os : executadas) {
            long minutos = minutos(os);
            for (ItemServico item : os.getItensServico()) {
                temposPorServico.computeIfAbsent(item.servicoId(), k -> new ArrayList<>()).add(minutos);
                nomes.putIfAbsent(item.servicoId(), item.nome());
            }
        }
        return temposPorServico.entrySet().stream()
                .map(e -> new TempoMedioExecucao.PorServico(
                        e.getKey(),
                        nomes.get(e.getKey()),
                        e.getValue().size(),
                        e.getValue().stream().mapToLong(Long::longValue).average().orElse(0),
                        servicos.findById(e.getKey()).map(Servico::getTempoEstimadoMinutos).orElse(null)))
                .sorted(Comparator.comparing(TempoMedioExecucao.PorServico::nome))
                .toList();
    }

    private static long minutos(OrdemServico os) {
        return os.tempoExecucao().map(Duration::toMinutes).orElse(0L);
    }
}
