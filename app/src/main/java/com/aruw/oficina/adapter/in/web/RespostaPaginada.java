package com.aruw.oficina.adapter.in.web;

import com.aruw.oficina.application.shared.Pagina;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.function.Function;

/** Página no corpo e totais nos cabeçalhos X-Total-Count e X-Total-Pages. */
public final class RespostaPaginada {

    private RespostaPaginada() {
    }

    public static <T> ResponseEntity<List<T>> de(Pagina<T> pagina) {
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(pagina.totalItens()))
                .header("X-Total-Pages", String.valueOf(pagina.totalPaginas()))
                .body(pagina.itens());
    }

    public static <T, R> ResponseEntity<List<R>> de(Pagina<T> pagina, Function<T, R> conversao) {
        return de(pagina.converter(conversao));
    }
}
