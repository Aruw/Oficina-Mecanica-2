package com.aruw.oficina.application.cliente.port.out;

import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.domain.cliente.Cliente;

import java.util.Optional;
import java.util.UUID;

public interface ClienteRepository {

    Cliente save(Cliente cliente);

    Optional<Cliente> findById(UUID id);

    Optional<Cliente> findByDocumentoValor(String documento);

    boolean existsByDocumentoValor(String documento);

    Pagina<Cliente> listar(int pagina, int tamanho);

    void delete(Cliente cliente);

    default Cliente obter(UUID id) {
        return findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Cliente", id));
    }
}
