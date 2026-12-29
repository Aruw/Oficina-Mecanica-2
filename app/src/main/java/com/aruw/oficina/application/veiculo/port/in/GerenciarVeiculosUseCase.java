package com.aruw.oficina.application.veiculo.port.in;

import com.aruw.oficina.application.veiculo.VeiculoCommand;
import com.aruw.oficina.domain.veiculo.Veiculo;

import java.util.List;
import java.util.UUID;

public interface GerenciarVeiculosUseCase {

    Veiculo criar(VeiculoCommand comando);

    Veiculo atualizar(UUID id, VeiculoCommand comando);

    Veiculo buscar(UUID id);

    List<Veiculo> listar(UUID clienteId);

    void remover(UUID id);
}
