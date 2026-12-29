package com.aruw.oficina.adapter.out.persistence.jpa;

import com.aruw.oficina.adapter.out.persistence.entity.OrdemServicoEntity;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface OrdemServicoJpaRepository extends JpaRepository<OrdemServicoEntity, UUID> {

    List<OrdemServicoEntity> findByStatusInOrderByCriadaEmAsc(Collection<StatusOrdemServico> status);

    List<OrdemServicoEntity> findByExecucaoIniciadaEmIsNotNullAndFinalizadaEmIsNotNull();

    boolean existsByClienteId(UUID clienteId);

    boolean existsByVeiculoId(UUID veiculoId);
}
