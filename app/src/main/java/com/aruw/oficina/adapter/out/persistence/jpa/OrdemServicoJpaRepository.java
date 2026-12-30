package com.aruw.oficina.adapter.out.persistence.jpa;

import com.aruw.oficina.adapter.out.persistence.entity.OrdemServicoEntity;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface OrdemServicoJpaRepository extends JpaRepository<OrdemServicoEntity, UUID>,
        JpaSpecificationExecutor<OrdemServicoEntity> {

    boolean existsByClienteId(UUID clienteId);

    boolean existsByVeiculoId(UUID veiculoId);

    boolean existsByStatusInAndItensPecaPecaId(Collection<StatusOrdemServico> status, UUID pecaId);

    @Query("""
            select count(os) as ordens, avg((os.finalizadaEm - os.execucaoIniciadaEm) by second) as mediaSegundos
            from OrdemServicoEntity os
            where os.execucaoIniciadaEm is not null and os.finalizadaEm is not null""")
    MediaGeral calcularMediaGeral();

    /** O "not exists" fica com um item por serviço em cada OS: um serviço repetido não conta a mesma OS duas vezes. */
    @Query("""
            select item.servicoId as servicoId, min(item.nome) as nome, count(item) as ordens,
                   avg((os.finalizadaEm - os.execucaoIniciadaEm) by second) as mediaSegundos,
                   min(servico.tempoEstimadoMinutos) as tempoEstimadoMinutos
            from OrdemServicoEntity os
            join os.itensServico item
            left join ServicoEntity servico on servico.id = item.servicoId
            where os.execucaoIniciadaEm is not null and os.finalizadaEm is not null
              and not exists (select 1 from os.itensServico repetido
                              where repetido.servicoId = item.servicoId and repetido.id < item.id)
            group by item.servicoId
            order by min(item.nome)""")
    List<MediaPorServico> calcularMediaPorServico();

    interface MediaGeral {
        long getOrdens();

        Double getMediaSegundos();
    }

    interface MediaPorServico {
        UUID getServicoId();

        String getNome();

        long getOrdens();

        double getMediaSegundos();

        Integer getTempoEstimadoMinutos();
    }
}
