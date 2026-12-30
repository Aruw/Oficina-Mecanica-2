package com.aruw.oficina.infrastructure.config;

import com.aruw.oficina.application.catalogo.ServicoService;
import com.aruw.oficina.application.estoque.BaixaEstoque;
import com.aruw.oficina.application.shared.port.out.PublicadorEventos;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.interceptor.TransactionAttribute;
import org.springframework.transaction.interceptor.TransactionAttributeSource;

import static org.assertj.core.api.Assertions.assertThat;

class CasosDeUsoConfigTest {

    private final TransactionAttributeSource fonte = CasosDeUsoConfig.atributosTransacionais();

    @Test
    void casosDeUsoSaoTransacionaisEConsultasSomenteLeitura() throws NoSuchMethodException {
        TransactionAttribute escrita = fonte.getTransactionAttribute(
                ServicoService.class.getMethod("remover", java.util.UUID.class), ServicoService.class);
        TransactionAttribute leitura = fonte.getTransactionAttribute(
                ServicoService.class.getMethod("listar", int.class, int.class), ServicoService.class);

        assertThat(escrita).isNotNull();
        assertThat(escrita.isReadOnly()).isFalse();
        assertThat(escrita.rollbackOn(new IllegalStateException())).isTrue();
        assertThat(leitura).isNotNull();
        assertThat(leitura.isReadOnly()).isTrue();
    }

    @Test
    void classesQueNaoSaoCasosDeUsoNaoAbremTransacao() throws NoSuchMethodException {
        assertThat(fonte.getTransactionAttribute(BaixaEstoque.class.getMethod("baixarItensDa",
                com.aruw.oficina.domain.ordemservico.OrdemServico.class), BaixaEstoque.class)).isNull();
        assertThat(fonte.getTransactionAttribute(PublicadorEventos.class.getMethods()[0], null)).isNull();
    }
}
