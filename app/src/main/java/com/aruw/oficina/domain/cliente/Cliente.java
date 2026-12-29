package com.aruw.oficina.domain.cliente;

import com.aruw.oficina.domain.shared.AggregateRoot;
import com.aruw.oficina.domain.shared.Documento;
import com.aruw.oficina.domain.shared.DomainException;

import java.time.Instant;
import java.util.UUID;

public class Cliente extends AggregateRoot {

    private final UUID id;
    private final Documento documento;
    private final Instant criadoEm;
    private String nome;
    private String email;
    private String telefone;

    public Cliente(String nome, Documento documento, String email, String telefone) {
        this(UUID.randomUUID(), documento, Instant.now());
        atualizar(nome, email, telefone);
    }

    private Cliente(UUID id, Documento documento, Instant criadoEm) {
        if (documento == null) {
            throw new DomainException("Documento do cliente é obrigatório");
        }
        this.id = id;
        this.documento = documento;
        this.criadoEm = criadoEm;
    }

    public static Cliente reconstituir(UUID id, String nome, Documento documento, String email, String telefone,
                                       Instant criadoEm) {
        Cliente cliente = new Cliente(id, documento, criadoEm);
        cliente.nome = nome;
        cliente.email = email;
        cliente.telefone = telefone;
        return cliente;
    }

    public void atualizar(String nome, String email, String telefone) {
        if (nome == null || nome.isBlank()) {
            throw new DomainException("Nome do cliente é obrigatório");
        }
        this.nome = nome.trim();
        this.email = email;
        this.telefone = telefone;
    }

    public boolean possuiEmail() {
        return email != null && !email.isBlank();
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Documento getDocumento() {
        return documento;
    }

    public String getEmail() {
        return email;
    }

    public String getTelefone() {
        return telefone;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
