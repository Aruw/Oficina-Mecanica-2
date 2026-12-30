package com.aruw.oficina.adapter.out.persistence;

import com.aruw.oficina.application.shared.Pagina;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.function.Function;

/** Converte entre a página da aplicação (a partir de 1) e a do Spring Data (a partir de 0). */
final class Paginacao {

    private Paginacao() {
    }

    /** O id desempata valores repetidos: sem ele um item poderia aparecer em duas páginas. */
    static Pageable ordenadaPor(String campo, int pagina, int tamanho) {
        return PageRequest.of(pagina - 1, tamanho, Sort.by(campo, "id"));
    }

    static <E, D> Pagina<D> paraDominio(Page<E> resultado, Function<E, D> conversao) {
        return new Pagina<>(resultado.stream().map(conversao).toList(), resultado.getNumber() + 1, resultado.getSize(),
                resultado.getTotalElements());
    }
}
