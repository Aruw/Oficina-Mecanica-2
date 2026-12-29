package com.aruw.oficina.adapter.out.persistence.jpa;

import com.aruw.oficina.adapter.out.persistence.entity.PecaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PecaJpaRepository extends JpaRepository<PecaEntity, UUID> {

    boolean existsByCodigo(String codigo);
}
