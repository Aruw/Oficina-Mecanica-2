package com.aruw.oficina.application.veiculo.port.out;

import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.domain.veiculo.Veiculo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VeiculoRepository {

    Veiculo save(Veiculo veiculo);

    Optional<Veiculo> findById(UUID id);

    Optional<Veiculo> findByPlacaValor(String placa);

    boolean existsByPlacaValor(String placa);

    boolean existsByClienteId(UUID clienteId);

    List<Veiculo> findByClienteId(UUID clienteId);

    List<Veiculo> findAll();

    void delete(Veiculo veiculo);

    default Veiculo obter(UUID id) {
        return findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Veículo", id));
    }
}
