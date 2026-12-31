package com.aruw.oficina.adapter.out.persistence;

import com.aruw.oficina.adapter.out.persistence.entity.VeiculoEntity;
import com.aruw.oficina.adapter.out.persistence.jpa.VeiculoJpaRepository;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.veiculo.port.out.VeiculoRepository;
import com.aruw.oficina.domain.shared.Placa;
import com.aruw.oficina.domain.veiculo.Veiculo;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class VeiculoPersistenceAdapter implements VeiculoRepository {

    private final VeiculoJpaRepository jpa;

    public VeiculoPersistenceAdapter(VeiculoJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Veiculo save(Veiculo veiculo) {
        VeiculoEntity entity = jpa.findById(veiculo.getId()).orElseGet(VeiculoEntity::new);
        entity.setId(veiculo.getId());
        entity.setPlaca(veiculo.getPlaca().getValor());
        entity.setMarca(veiculo.getMarca());
        entity.setModelo(veiculo.getModelo());
        entity.setAno(veiculo.getAno());
        entity.setClienteId(veiculo.getClienteId());
        entity.setCriadoEm(veiculo.getCriadoEm());
        // Grava já: um cadastro simultâneo do mesmo veículo é detectado aqui, antes das próximas regras
        jpa.saveAndFlush(entity);
        return veiculo;
    }

    @Override
    public Optional<Veiculo> findById(UUID id) {
        return jpa.findById(id).map(VeiculoPersistenceAdapter::paraDominio);
    }

    @Override
    public Optional<Veiculo> findByPlacaValor(String placa) {
        return jpa.findByPlaca(placa).map(VeiculoPersistenceAdapter::paraDominio);
    }

    @Override
    public boolean existsByPlacaValor(String placa) {
        return jpa.existsByPlaca(placa);
    }

    @Override
    public boolean existsByClienteId(UUID clienteId) {
        return jpa.existsByClienteId(clienteId);
    }

    @Override
    public Pagina<Veiculo> listar(int pagina, int tamanho) {
        return Paginacao.paraDominio(jpa.findAll(Paginacao.ordenadaPor("placa", pagina, tamanho)),
                VeiculoPersistenceAdapter::paraDominio);
    }

    @Override
    public Pagina<Veiculo> listarPorCliente(UUID clienteId, int pagina, int tamanho) {
        return Paginacao.paraDominio(jpa.findByClienteId(clienteId, Paginacao.ordenadaPor("placa", pagina, tamanho)),
                VeiculoPersistenceAdapter::paraDominio);
    }

    @Override
    public void delete(Veiculo veiculo) {
        jpa.deleteById(veiculo.getId());
    }

    private static Veiculo paraDominio(VeiculoEntity e) {
        return Veiculo.reconstituir(e.getId(), Placa.of(e.getPlaca()), e.getMarca(), e.getModelo(), e.getAno(),
                e.getClienteId(), e.getCriadoEm());
    }
}
