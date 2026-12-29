package com.aruw.oficina.application.shared;

import java.util.List;
import java.util.function.Function;

public record Pagina<T>(List<T> itens, int numero, int tamanho, long totalItens) {

    public static <T> Pagina<T> vazia(int numero, int tamanho) {
        return new Pagina<>(List.of(), numero, tamanho, 0);
    }

    public long totalPaginas() {
        return (totalItens + tamanho - 1) / tamanho;
    }

    public <R> Pagina<R> converter(Function<T, R> conversao) {
        return new Pagina<>(itens.stream().map(conversao).toList(), numero, tamanho, totalItens);
    }
}
