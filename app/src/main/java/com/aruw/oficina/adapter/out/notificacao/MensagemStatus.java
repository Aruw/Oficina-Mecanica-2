package com.aruw.oficina.adapter.out.notificacao;

import com.aruw.oficina.application.ordemservico.NotificacaoStatus;

import java.text.NumberFormat;
import java.util.Locale;

final class MensagemStatus {

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    private MensagemStatus() {
    }

    static String assunto(NotificacaoStatus n) {
        return "Oficina Mecânica — OS " + abreviar(n) + ": " + n.statusDescricao();
    }

    static String corpo(NotificacaoStatus n, String urlPublica) {
        String base = urlPublica + "/api/public/ordens-servico/" + n.ordemServicoId();
        StringBuilder texto = new StringBuilder()
                .append("Olá, ").append(n.nomeCliente()).append("!\n\n")
                .append("A ordem de serviço ").append(n.ordemServicoId());
        if (n.placa() != null) {
            texto.append(" do veículo ").append(n.placa());
        }
        texto.append(" está agora com o status: ").append(n.statusDescricao()).append(".\n\n");
        if (n.aguardaAprovacao() && n.valorOrcamento() != null) {
            texto.append("Orçamento: ").append(NumberFormat.getCurrencyInstance(PT_BR).format(n.valorOrcamento()))
                    .append("\nPara aprovar:  POST ").append(base).append("/orcamento/aprovacao")
                    .append("\nPara recusar:  POST ").append(base).append("/orcamento/rejeicao")
                    .append("\n(corpo: {\"documento\": \"seu CPF/CNPJ\"})\n\n");
        }
        texto.append("Acompanhe: GET ").append(base).append("/status?documento=<seu CPF/CNPJ>\n\n")
                .append("Oficina Mecânica");
        return texto.toString();
    }

    private static String abreviar(NotificacaoStatus n) {
        return n.ordemServicoId().toString().substring(0, 8);
    }
}
