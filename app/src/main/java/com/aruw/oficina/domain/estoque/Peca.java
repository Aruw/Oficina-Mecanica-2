package com.aruw.oficina.domain.estoque;

import com.aruw.oficina.domain.estoque.evento.EstoqueAbaixoDoMinimo;
import com.aruw.oficina.domain.shared.AggregateRoot;
import com.aruw.oficina.domain.shared.Dinheiro;
import com.aruw.oficina.domain.shared.DomainException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class Peca extends AggregateRoot {

    private final UUID id;
    private final String codigo;
    private String nome;
    private String descricao;
    private TipoItemEstoque tipo;
    private BigDecimal precoUnitario;
    private int quantidadeEstoque;
    private int estoqueMinimo;

    public Peca(String codigo, String nome, String descricao, TipoItemEstoque tipo,
                BigDecimal precoUnitario, int quantidadeInicial, int estoqueMinimo) {
        if (codigo == null || codigo.isBlank()) {
            throw new DomainException("Código da peça/insumo é obrigatório");
        }
        if (quantidadeInicial < 0) {
            throw new DomainException("Quantidade inicial não pode ser negativa");
        }
        this.id = UUID.randomUUID();
        this.codigo = normalizarCodigo(codigo);
        this.quantidadeEstoque = quantidadeInicial;
        atualizar(nome, descricao, tipo, precoUnitario, estoqueMinimo);
    }

    private Peca(UUID id, String codigo) {
        this.id = id;
        this.codigo = codigo;
    }

    public static Peca reconstituir(UUID id, String codigo, String nome, String descricao, TipoItemEstoque tipo,
                                    BigDecimal precoUnitario, int quantidadeEstoque, int estoqueMinimo) {
        Peca peca = new Peca(id, codigo);
        peca.nome = nome;
        peca.descricao = descricao;
        peca.tipo = tipo;
        peca.precoUnitario = precoUnitario;
        peca.quantidadeEstoque = quantidadeEstoque;
        peca.estoqueMinimo = estoqueMinimo;
        return peca;
    }

    public static String normalizarCodigo(String codigo) {
        return codigo.trim().toUpperCase();
    }

    public void atualizar(String nome, String descricao, TipoItemEstoque tipo, BigDecimal precoUnitario, int estoqueMinimo) {
        if (nome == null || nome.isBlank()) {
            throw new DomainException("Nome da peça/insumo é obrigatório");
        }
        if (tipo == null) {
            throw new DomainException("Tipo (PECA ou INSUMO) é obrigatório");
        }
        BigDecimal precoValidado = Dinheiro.validarPreco(precoUnitario, "Preço unitário");
        if (estoqueMinimo < 0) {
            throw new DomainException("Estoque mínimo não pode ser negativo");
        }
        this.nome = nome.trim();
        this.descricao = descricao;
        this.tipo = tipo;
        this.precoUnitario = precoValidado;
        this.estoqueMinimo = estoqueMinimo;
    }

    public void darEntrada(int quantidade) {
        validarQuantidade(quantidade);
        if (quantidade > Integer.MAX_VALUE - quantidadeEstoque) {
            throw new DomainException("Entrada excede o saldo máximo de estoque");
        }
        this.quantidadeEstoque += quantidade;
    }

    public void darBaixa(int quantidade) {
        validarQuantidade(quantidade);
        if (!possuiDisponivel(quantidade)) {
            throw new EstoqueInsuficienteException(codigo, quantidadeEstoque, quantidade);
        }
        this.quantidadeEstoque -= quantidade;
        if (abaixoDoMinimo()) {
            registrarEvento(new EstoqueAbaixoDoMinimo(id, codigo, quantidadeEstoque, estoqueMinimo, Instant.now()));
        }
    }

    public boolean possuiDisponivel(long quantidade) {
        return quantidadeEstoque >= quantidade;
    }

    public boolean abaixoDoMinimo() {
        return quantidadeEstoque <= estoqueMinimo;
    }

    private static void validarQuantidade(int quantidade) {
        if (quantidade <= 0) {
            throw new DomainException("Quantidade deve ser maior que zero");
        }
    }

    public UUID getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public TipoItemEstoque getTipo() {
        return tipo;
    }

    public BigDecimal getPrecoUnitario() {
        return precoUnitario;
    }

    public int getQuantidadeEstoque() {
        return quantidadeEstoque;
    }

    public int getEstoqueMinimo() {
        return estoqueMinimo;
    }
}
