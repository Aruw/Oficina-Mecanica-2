package com.aruw.oficina.adapter.out.persistence.jpa;

import com.aruw.oficina.adapter.out.persistence.entity.VeiculoEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface VeiculoJpaRepository extends JpaRepository<VeiculoEntity, UUID> {

    Optional<VeiculoEntity> findByPlaca(String placa);

    boolean existsByPlaca(String placa);

    boolean existsByClienteId(UUID clienteId);

    Page<VeiculoEntity> findByClienteId(UUID clienteId, Pageable pagina);
}
