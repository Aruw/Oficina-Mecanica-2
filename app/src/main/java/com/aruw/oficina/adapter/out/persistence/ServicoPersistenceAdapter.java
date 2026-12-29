package com.aruw.oficina.adapter.out.persistence;

import com.aruw.oficina.adapter.out.persistence.entity.ServicoEntity;
import com.aruw.oficina.adapter.out.persistence.jpa.ServicoJpaRepository;
import com.aruw.oficina.application.catalogo.port.out.ServicoRepository;
import com.aruw.oficina.domain.catalogo.Servico;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class ServicoPersistenceAdapter implements ServicoRepository {

    private final ServicoJpaRepository jpa;

    public ServicoPersistenceAdapter(ServicoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Servico save(Servico servico) {
        ServicoEntity entity = jpa.findById(servico.getId()).orElseGet(ServicoEntity::new);
        entity.setId(servico.getId());
        entity.setNome(servico.getNome());
        entity.setDescricao(servico.getDescricao());
        entity.setPreco(servico.getPreco());
        entity.setTempoEstimadoMinutos(servico.getTempoEstimadoMinutos());
        entity.setAtivo(servico.isAtivo());
        jpa.save(entity);
        return servico;
    }

    @Override
    public Optional<Servico> findById(UUID id) {
        return jpa.findById(id).map(ServicoPersistenceAdapter::paraDominio);
    }

    @Override
    public List<Servico> findAll() {
        return jpa.findAll().stream().map(ServicoPersistenceAdapter::paraDominio).toList();
    }

    @Override
    public void delete(Servico servico) {
        jpa.deleteById(servico.getId());
    }

    private static Servico paraDominio(ServicoEntity e) {
        return Servico.reconstituir(e.getId(), e.getNome(), e.getDescricao(), e.getPreco(),
                e.getTempoEstimadoMinutos(), e.isAtivo());
    }
}
