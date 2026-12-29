package com.aruw.oficina.adapter.in.web.webhook;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VerificadorAssinaturaTest {

    private final VerificadorAssinatura verificador = new VerificadorAssinatura(new WebhookProperties("segredo"));

    @Test
    void aceitaAssinaturaHmacCorreta() {
        String corpo = "{\"decisao\":\"APROVADO\"}";
        String assinatura = VerificadorAssinatura.PREFIXO + verificador.assinar(corpo);
        assertThatCode(() -> verificador.validar(corpo, assinatura)).doesNotThrowAnyException();
        assertThatCode(() -> verificador.validar(corpo, assinatura.toUpperCase().replace("SHA256=", "sha256=")))
                .doesNotThrowAnyException();
    }

    @Test
    void recusaAssinaturaAusenteMalFormadaOuDeOutroCorpo() {
        String assinaturaDeOutroCorpo = VerificadorAssinatura.PREFIXO + verificador.assinar("{}");
        assertThatThrownBy(() -> verificador.validar("{}", null)).isInstanceOf(AssinaturaInvalidaException.class);
        assertThatThrownBy(() -> verificador.validar("{}", "abc")).isInstanceOf(AssinaturaInvalidaException.class);
        assertThatThrownBy(() -> verificador.validar("{\"a\":1}", assinaturaDeOutroCorpo))
                .isInstanceOf(AssinaturaInvalidaException.class);
    }

    @Test
    void semSegredoConfiguradoOWebhookFicaDesabilitado() {
        VerificadorAssinatura semSegredo = new VerificadorAssinatura(new WebhookProperties(null));
        assertThatThrownBy(() -> semSegredo.validar("{}", "sha256=00"))
                .isInstanceOf(AssinaturaInvalidaException.class).hasMessageContaining("WEBHOOK_SECRET");
    }
}
