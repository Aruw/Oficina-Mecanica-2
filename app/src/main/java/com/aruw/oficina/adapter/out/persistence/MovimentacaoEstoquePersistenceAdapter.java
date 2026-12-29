package com.aruw.oficina.adapter.out.persistence;

import com.aruw.oficina.adapter.out.persistence.entity.MovimentacaoEstoqueEntity;
import com.aruw.oficina.adapter.out.persistence.jpa.MovimentacaoEstoqueJpaRepository;
import com.aruw.oficina.application.estoque.port.out.MovimentacaoEstoqueRepository;
import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class MovimentacaoEstoquePersistenceAdapter implements MovimentacaoEstoqueRepository {

    private final MovimentacaoEstoqueJpaRepository jpa;

    public MovimentacaoEstoquePersistenceAdapter(MovimentacaoEstoqueJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public MovimentacaoEstoque save(MovimentacaoEstoque movimentacao) {
        jpa.save(MovimentacaoEstoqueEntity.de(movimentacao));
        return movimentacao;
    }

    @Override
    public List<MovimentacaoEstoque> findByPecaIdOrderByDataHoraDesc(UUID pecaId) {
        return jpa.findByPecaIdOrderByDataHoraDesc(pecaId).stream().map(MovimentacaoEstoqueEntity::paraDominio).toList();
    }
}
