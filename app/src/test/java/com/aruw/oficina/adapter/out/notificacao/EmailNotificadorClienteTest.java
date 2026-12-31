package com.aruw.oficina.adapter.out.notificacao;

import com.aruw.oficina.application.ordemservico.NotificacaoStatus;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class EmailNotificadorClienteTest {

    private final JavaMailSender mailSender = mock(JavaMailSender.class);
    private final NotificacaoProperties properties = new NotificacaoProperties(true, "oficina@teste.com", "https://api.oficina");
    private final EmailNotificadorCliente notificador = new EmailNotificadorCliente(mailSender, properties);
    private final UUID osId = UUID.fromString("0f0e0d0c-0000-4000-8000-000000000001");

    @Test
    void enviaEmailComOrcamentoEComoResponder() {
        notificador.notificar(new NotificacaoStatus(osId, "Maria", "maria@email.com", "ABC1D23",
                StatusOrdemServico.AGUARDANDO_APROVACAO, new BigDecimal("380.00")));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage email = captor.getValue();
        assertThat(email.getTo()).containsExactly("maria@email.com");
        assertThat(email.getFrom()).isEqualTo("oficina@teste.com");
        assertThat(email.getSubject()).isEqualTo("Oficina Mecânica — OS 0f0e0d0c: Aguardando aprovação");
        assertThat(email.getText())
                .contains("Olá, Maria!", "ABC1D23", "Aguardando aprovação", "380,00")
                .contains("Para aprovar ou recusar, responda a este e-mail")
                .contains("https://api.oficina/api/public/ordens-servico/" + osId + "/status");
    }

    @Test
    void emailDeStatusSemOrcamentoNaoPedeDecisaoEFalhaDeEnvioNaoPropaga() {
        doThrow(new MailSendException("SMTP fora")).when(mailSender).send(any(SimpleMailMessage.class));
        NotificacaoStatus emExecucao = new NotificacaoStatus(osId, "João", "joao@email.com", null,
                StatusOrdemServico.EM_EXECUCAO, null);

        assertThatCode(() -> notificador.notificar(emExecucao)).doesNotThrowAnyException();

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertThat(captor.getValue().getText()).contains("Em execução").doesNotContain("aprovar", "veículo");
    }

    @Test
    void propriedadesTemValoresPadraoEAdaptadorDeLogNaoFalha() {
        NotificacaoProperties padrao = new NotificacaoProperties(false, null, " ");
        assertThat(padrao.remetente()).isNotBlank();
        assertThat(padrao.urlPublica()).isEqualTo("http://localhost:8080");
        assertThatCode(() -> new LogNotificadorCliente().notificar(new NotificacaoStatus(osId, "Ana", "a@a.com", null,
                StatusOrdemServico.RECEBIDA, null))).doesNotThrowAnyException();
    }
}
