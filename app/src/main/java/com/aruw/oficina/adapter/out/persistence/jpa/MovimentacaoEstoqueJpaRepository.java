package com.aruw.oficina.adapter.out.persistence.jpa;

import com.aruw.oficina.adapter.out.persistence.entity.MovimentacaoEstoqueEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MovimentacaoEstoqueJpaRepository extends JpaRepository<MovimentacaoEstoqueEntity, UUID> {

    Page<MovimentacaoEstoqueEntity> findByPecaIdOrderByDataHoraDescIdAsc(UUID pecaId, Pageable pagina);
}
