package com.aruw.oficina.application.veiculo.port.in;

import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.veiculo.VeiculoCommand;
import com.aruw.oficina.domain.veiculo.Veiculo;

import java.util.UUID;

public interface GerenciarVeiculosUseCase {

    Veiculo criar(VeiculoCommand comando);

    Veiculo atualizar(UUID id, VeiculoCommand comando);

    Veiculo buscar(UUID id);

    Pagina<Veiculo> listar(UUID clienteId, int pagina, int tamanho);

    void remover(UUID id);
}
