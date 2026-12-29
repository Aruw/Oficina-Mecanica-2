package com.aruw.oficina.adapter.out.persistence;

import com.aruw.oficina.adapter.out.persistence.entity.ItemPecaEntity;
import com.aruw.oficina.adapter.out.persistence.entity.ItemServicoEntity;
import com.aruw.oficina.adapter.out.persistence.entity.MudancaStatusEmbeddable;
import com.aruw.oficina.adapter.out.persistence.entity.OrcamentoEmbeddable;
import com.aruw.oficina.adapter.out.persistence.entity.OrdemServicoEntity;
import com.aruw.oficina.adapter.out.persistence.jpa.OrdemServicoJpaRepository;
import com.aruw.oficina.application.ordemservico.port.out.OrdemServicoRepository;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.domain.ordemservico.ItemPeca;
import com.aruw.oficina.domain.ordemservico.ItemServico;
import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import jakarta.persistence.criteria.CriteriaBuilder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Component
public class OrdemServicoPersistenceAdapter implements OrdemServicoRepository {

    private final OrdemServicoJpaRepository jpa;

    public OrdemServicoPersistenceAdapter(OrdemServicoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public OrdemServico save(OrdemServico os) {
        OrdemServicoEntity entity = jpa.findById(os.getId()).orElseGet(OrdemServicoEntity::new);
        entity.setId(os.getId());
        entity.setClienteId(os.getClienteId());
        entity.setVeiculoId(os.getVeiculoId());
        entity.setStatus(os.getStatus());
        entity.setDescricaoProblema(os.getDescricaoProblema());
        entity.setOrcamento(os.getOrcamento().map(OrcamentoEmbeddable::de).orElse(null));
        entity.setCriadaEm(os.getCriadaEm());
        entity.setDiagnosticoIniciadoEm(os.getDiagnosticoIniciadoEm());
        entity.setExecucaoIniciadaEm(os.getExecucaoIniciadaEm());
        entity.setFinalizadaEm(os.getFinalizadaEm());
        entity.setEntregueEm(os.getEntregueEm());
        sincronizar(entity.getItensServico(), os.getItensServico(), ItemServico::id, ItemServicoEntity::getId,
                ItemServicoEntity::de);
        sincronizar(entity.getItensPeca(), os.getItensPeca(), ItemPeca::id, ItemPecaEntity::getId, ItemPecaEntity::de);
        os.getHistorico().stream()
                .skip(entity.getHistorico().size())
                .map(MudancaStatusEmbeddable::de)
                .forEach(entity.getHistorico()::add);
        jpa.save(entity);
        return os;
    }

    private static <D, E> void sincronizar(List<E> persistidos, List<D> atuais, Function<D, UUID> idDominio,
                                           Function<E, UUID> idEntidade, Function<D, E> converter) {
        Set<UUID> idsAtuais = atuais.stream().map(idDominio).collect(Collectors.toSet());
        persistidos.removeIf(Predicate.not(e -> idsAtuais.contains(idEntidade.apply(e))));
        Set<UUID> idsPersistidos = persistidos.stream().map(idEntidade).collect(Collectors.toSet());
        atuais.stream()
                .filter(item -> !idsPersistidos.contains(idDominio.apply(item)))
                .map(converter)
                .forEach(persistidos::add);
    }

    @Override
    public Optional<OrdemServico> findById(UUID id) {
        return jpa.findById(id).map(OrdemServicoPersistenceAdapter::paraDominio);
    }

    @Override
    public Pagina<OrdemServico> listarPorOrdemDeAtendimento(Collection<StatusOrdemServico> status, int pagina,
                                                            int tamanho) {
        Page<OrdemServicoEntity> resultado = jpa.findAll(porOrdemDeAtendimento(status),
                PageRequest.of(pagina - 1, tamanho));
        return new Pagina<>(resultado.map(OrdemServicoPersistenceAdapter::paraDominio).getContent(), pagina, tamanho,
                resultado.getTotalElements());
    }

    private static Specification<OrdemServicoEntity> porOrdemDeAtendimento(Collection<StatusOrdemServico> status) {
        return (os, consulta, cb) -> {
            CriteriaBuilder.SimpleCase<StatusOrdemServico, Integer> prioridade = cb.selectCase(os.get("status"));
            status.forEach(s -> prioridade.when(s, s.prioridade()));
            consulta.orderBy(cb.asc(prioridade.otherwise(Integer.MAX_VALUE)), cb.asc(os.get("criadaEm")),
                    cb.asc(os.get("id")));
            return os.get("status").in(status);
        };
    }

    @Override
    public boolean existsByClienteId(UUID clienteId) {
        return jpa.existsByClienteId(clienteId);
    }

    @Override
    public boolean existsByVeiculoId(UUID veiculoId) {
        return jpa.existsByVeiculoId(veiculoId);
    }

    @Override
    public List<OrdemServico> findExecutadas() {
        return jpa.findByExecucaoIniciadaEmIsNotNullAndFinalizadaEmIsNotNull().stream()
                .map(OrdemServicoPersistenceAdapter::paraDominio)
                .toList();
    }

    private static OrdemServico paraDominio(OrdemServicoEntity e) {
        return OrdemServico.reconstituir(new OrdemServico.Dados(
                e.getId(),
                e.getClienteId(),
                e.getVeiculoId(),
                e.getStatus(),
                e.getDescricaoProblema(),
                e.getItensServico().stream().map(ItemServicoEntity::paraDominio).toList(),
                e.getItensPeca().stream().map(ItemPecaEntity::paraDominio).toList(),
                e.getOrcamento() == null ? null : e.getOrcamento().paraDominio(),
                e.getHistorico().stream().map(MudancaStatusEmbeddable::paraDominio).toList(),
                e.getCriadaEm(),
                e.getDiagnosticoIniciadoEm(),
                e.getExecucaoIniciadaEm(),
                e.getFinalizadaEm(),
                e.getEntregueEm()));
    }
}
