package com.aruw.oficina.adapter.out.persistence.jpa;

import com.aruw.oficina.adapter.out.persistence.entity.ServicoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ServicoJpaRepository extends JpaRepository<ServicoEntity, UUID> {
}
