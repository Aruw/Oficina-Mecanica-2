package com.aruw.oficina.adapter.out.persistence;

import com.aruw.oficina.adapter.out.persistence.entity.MovimentacaoEstoqueEntity;
import com.aruw.oficina.adapter.out.persistence.jpa.MovimentacaoEstoqueJpaRepository;
import com.aruw.oficina.application.estoque.port.out.MovimentacaoEstoqueRepository;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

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
    public Pagina<MovimentacaoEstoque> listarPorPeca(UUID pecaId, int pagina, int tamanho) {
        return Paginacao.paraDominio(
                jpa.findByPecaIdOrderByDataHoraDescIdAsc(pecaId, PageRequest.of(pagina - 1, tamanho)),
                MovimentacaoEstoqueEntity::paraDominio);
    }
}
