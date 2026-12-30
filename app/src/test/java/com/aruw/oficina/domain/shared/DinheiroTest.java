package com.aruw.oficina.domain.shared;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DinheiroTest {

    @Test
    void aceitaDeZeroAteOMaximoComDuasCasas() {
        assertThat(Dinheiro.validarPreco(BigDecimal.ZERO, "Preço")).isEqualTo(new BigDecimal("0.00"));
        assertThat(Dinheiro.validarPreco(new BigDecimal("10.555"), "Preço")).isEqualTo(new BigDecimal("10.56"));
        assertThat(Dinheiro.validarPreco(Dinheiro.MAXIMO, "Preço")).isEqualTo(Dinheiro.MAXIMO);
    }

    @Test
    void recusaNuloNegativoEAcimaDoMaximo() {
        BigDecimal negativo = new BigDecimal("-0.01");
        BigDecimal arredondaAcimaDoMaximo = new BigDecimal("9999999999.996");
        assertThatThrownBy(() -> Dinheiro.validarPreco(null, "Preço")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> Dinheiro.validarPreco(negativo, "Preço")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> Dinheiro.validarPreco(arredondaAcimaDoMaximo, "Preço"))
                .isInstanceOf(DomainException.class).hasMessageContaining("excede o máximo");
    }
}
