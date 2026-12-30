package com.aruw.oficina.adapter.out.persistence;

import com.aruw.oficina.adapter.out.persistence.entity.PecaEntity;
import com.aruw.oficina.adapter.out.persistence.jpa.PecaJpaRepository;
import com.aruw.oficina.application.estoque.port.out.PecaRepository;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.domain.estoque.Peca;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class PecaPersistenceAdapter implements PecaRepository {

    private final PecaJpaRepository jpa;

    public PecaPersistenceAdapter(PecaJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Peca save(Peca peca) {
        PecaEntity entity = jpa.findById(peca.getId()).orElseGet(PecaEntity::new);
        entity.setId(peca.getId());
        entity.setCodigo(peca.getCodigo());
        entity.setNome(peca.getNome());
        entity.setDescricao(peca.getDescricao());
        entity.setTipo(peca.getTipo());
        entity.setPrecoUnitario(peca.getPrecoUnitario());
        entity.setQuantidadeEstoque(peca.getQuantidadeEstoque());
        entity.setEstoqueMinimo(peca.getEstoqueMinimo());
        jpa.save(entity);
        return peca;
    }

    @Override
    public Optional<Peca> findById(UUID id) {
        return jpa.findById(id).map(PecaPersistenceAdapter::paraDominio);
    }

    @Override
    public Optional<Peca> findByIdParaBaixa(UUID id) {
        return jpa.findByIdComBloqueio(id).map(PecaPersistenceAdapter::paraDominio);
    }

    @Override
    public boolean existsByCodigo(String codigo) {
        return jpa.existsByCodigo(codigo);
    }

    @Override
    public Pagina<Peca> listar(int pagina, int tamanho) {
        return Paginacao.paraDominio(jpa.findAll(Paginacao.ordenadaPor("codigo", pagina, tamanho)),
                PecaPersistenceAdapter::paraDominio);
    }

    @Override
    public Pagina<Peca> listarAbaixoDoMinimo(int pagina, int tamanho) {
        return Paginacao.paraDominio(jpa.findAbaixoDoMinimo(Paginacao.ordenadaPor("codigo", pagina, tamanho)),
                PecaPersistenceAdapter::paraDominio);
    }

    @Override
    public void delete(Peca peca) {
        jpa.deleteById(peca.getId());
    }

    private static Peca paraDominio(PecaEntity e) {
        return Peca.reconstituir(e.getId(), e.getCodigo(), e.getNome(), e.getDescricao(), e.getTipo(),
                e.getPrecoUnitario(), e.getQuantidadeEstoque(), e.getEstoqueMinimo());
    }
}
