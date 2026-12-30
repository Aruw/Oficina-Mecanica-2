package com.aruw.oficina.domain.shared;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Regras comuns aos valores em reais. O máximo é o que cabe nas colunas NUMERIC(12,2) do banco. */
public final class Dinheiro {

    public static final String MAXIMO_TEXTO = "9999999999.99";
    public static final BigDecimal MAXIMO = new BigDecimal(MAXIMO_TEXTO);

    private Dinheiro() {
    }

    public static BigDecimal validarPreco(BigDecimal preco, String campo) {
        if (preco == null || preco.signum() < 0) {
            throw new DomainException(campo + " deve ser maior ou igual a zero");
        }
        BigDecimal arredondado = preco.setScale(2, RoundingMode.HALF_EVEN);
        if (arredondado.compareTo(MAXIMO) > 0) {
            throw new DomainException(campo + " excede o máximo permitido (R$ " + MAXIMO_TEXTO + ")");
        }
        return arredondado;
    }
}
