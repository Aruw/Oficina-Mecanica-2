package com.aruw.oficina.adapter.out.persistence;

import com.aruw.oficina.adapter.out.persistence.entity.ClienteEntity;
import com.aruw.oficina.adapter.out.persistence.jpa.ClienteJpaRepository;
import com.aruw.oficina.application.cliente.port.out.ClienteRepository;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.domain.cliente.Cliente;
import com.aruw.oficina.domain.shared.Documento;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class ClientePersistenceAdapter implements ClienteRepository {

    private final ClienteJpaRepository jpa;

    public ClientePersistenceAdapter(ClienteJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Cliente save(Cliente cliente) {
        ClienteEntity entity = jpa.findById(cliente.getId()).orElseGet(ClienteEntity::new);
        entity.setId(cliente.getId());
        entity.setNome(cliente.getNome());
        entity.setDocumento(cliente.getDocumento().getValor());
        entity.setTipoDocumento(cliente.getDocumento().getTipo());
        entity.setEmail(cliente.getEmail());
        entity.setTelefone(cliente.getTelefone());
        entity.setCriadoEm(cliente.getCriadoEm());
        // Grava já: um cadastro simultâneo do mesmo documento é detectado aqui, antes das próximas regras
        jpa.saveAndFlush(entity);
        return cliente;
    }

    @Override
    public Optional<Cliente> findById(UUID id) {
        return jpa.findById(id).map(ClientePersistenceAdapter::paraDominio);
    }

    @Override
    public Optional<Cliente> findByDocumentoValor(String documento) {
        return jpa.findByDocumento(documento).map(ClientePersistenceAdapter::paraDominio);
    }

    @Override
    public boolean existsByDocumentoValor(String documento) {
        return jpa.existsByDocumento(documento);
    }

    @Override
    public Pagina<Cliente> listar(int pagina, int tamanho) {
        return Paginacao.paraDominio(jpa.findAll(Paginacao.ordenadaPor("nome", pagina, tamanho)),
                ClientePersistenceAdapter::paraDominio);
    }

    @Override
    public void delete(Cliente cliente) {
        jpa.deleteById(cliente.getId());
    }

    private static Cliente paraDominio(ClienteEntity e) {
        return Cliente.reconstituir(e.getId(), e.getNome(), Documento.of(e.getDocumento()), e.getEmail(),
                e.getTelefone(), e.getCriadoEm());
    }
}
