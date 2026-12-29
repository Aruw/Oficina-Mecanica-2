package com.aruw.oficina.domain.catalogo;

import com.aruw.oficina.domain.shared.AggregateRoot;
import com.aruw.oficina.domain.shared.DomainException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

public class Servico extends AggregateRoot {

    private final UUID id;
    private String nome;
    private String descricao;
    private BigDecimal preco;
    private int tempoEstimadoMinutos;
    private boolean ativo;

    public Servico(String nome, String descricao, BigDecimal preco, int tempoEstimadoMinutos) {
        this.id = UUID.randomUUID();
        this.ativo = true;
        atualizar(nome, descricao, preco, tempoEstimadoMinutos);
    }

    private Servico(UUID id) {
        this.id = id;
    }

    public static Servico reconstituir(UUID id, String nome, String descricao, BigDecimal preco,
                                       int tempoEstimadoMinutos, boolean ativo) {
        Servico servico = new Servico(id);
        servico.nome = nome;
        servico.descricao = descricao;
        servico.preco = preco;
        servico.tempoEstimadoMinutos = tempoEstimadoMinutos;
        servico.ativo = ativo;
        return servico;
    }

    public void atualizar(String nome, String descricao, BigDecimal preco, int tempoEstimadoMinutos) {
        if (nome == null || nome.isBlank()) {
            throw new DomainException("Nome do serviço é obrigatório");
        }
        if (preco == null || preco.signum() < 0) {
            throw new DomainException("Preço do serviço deve ser maior ou igual a zero");
        }
        if (tempoEstimadoMinutos <= 0) {
            throw new DomainException("Tempo estimado do serviço deve ser positivo");
        }
        this.nome = nome.trim();
        this.descricao = descricao;
        this.preco = preco.setScale(2, RoundingMode.HALF_EVEN);
        this.tempoEstimadoMinutos = tempoEstimadoMinutos;
    }

    public void ativar() {
        this.ativo = true;
    }

    public void desativar() {
        this.ativo = false;
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public BigDecimal getPreco() {
        return preco;
    }

    public int getTempoEstimadoMinutos() {
        return tempoEstimadoMinutos;
    }

    public boolean isAtivo() {
        return ativo;
    }
}
