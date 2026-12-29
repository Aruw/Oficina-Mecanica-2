package com.aruw.oficina.application.cliente.port.in;

import com.aruw.oficina.application.cliente.ClienteCommand;
import com.aruw.oficina.domain.cliente.Cliente;

import java.util.List;
import java.util.UUID;

public interface GerenciarClientesUseCase {

    Cliente criar(ClienteCommand comando);

    Cliente atualizar(UUID id, ClienteCommand comando);

    Cliente buscar(UUID id);

    Cliente buscarPorDocumento(String documento);

    List<Cliente> listar();

    void remover(UUID id);
}
