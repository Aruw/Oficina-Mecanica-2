package com.aruw.oficina.application.cliente.port.in;

import com.aruw.oficina.application.cliente.ClienteCommand;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.domain.cliente.Cliente;

import java.util.UUID;

public interface GerenciarClientesUseCase {

    Cliente criar(ClienteCommand comando);

    Cliente atualizar(UUID id, ClienteCommand comando);

    Cliente buscar(UUID id);

    Cliente buscarPorDocumento(String documento);

    Pagina<Cliente> listar(int pagina, int tamanho);

    void remover(UUID id);
}
