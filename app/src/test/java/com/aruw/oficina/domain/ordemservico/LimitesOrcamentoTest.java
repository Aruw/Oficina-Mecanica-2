package com.aruw.oficina.domain.ordemservico;

import com.aruw.oficina.domain.shared.DomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LimitesOrcamentoTest {

    private final OrdemServico os = OrdemServico.abrir(UUID.randomUUID(), UUID.randomUUID(), "Revisão");

    @Test
    void limitaAQuantidadeDoServico() {
        UUID servico = UUID.randomUUID();
        assertThat(os.adicionarServico(servico, "Troca", BigDecimal.TEN, ItemServico.QUANTIDADE_MAXIMA).quantidade())
                .isEqualTo(ItemServico.QUANTIDADE_MAXIMA);
        assertThatThrownBy(() -> os.adicionarServico(servico, "Troca", BigDecimal.TEN, ItemServico.QUANTIDADE_MAXIMA + 1))
                .isInstanceOf(DomainException.class).hasMessageContaining("no máximo");
    }

    @Test
    void recusaOrcamentoAcimaDoValorSuportado() {
        assertThat(Orcamento.gerar(Orcamento.VALOR_MAXIMO, BigDecimal.ZERO).valorTotal())
                .isEqualByComparingTo(Orcamento.VALOR_MAXIMO);
        BigDecimal centavo = new BigDecimal("0.01");
        assertThatThrownBy(() -> Orcamento.gerar(Orcamento.VALOR_MAXIMO, centavo))
                .isInstanceOf(DomainException.class).hasMessageContaining("excede o máximo");
    }
}
