package com.aruw.oficina.adapter.in.web.webhook;

import com.aruw.oficina.application.ordemservico.DecisaoExternaCommand;
import com.aruw.oficina.application.ordemservico.ResultadoDecisaoExterna;
import com.aruw.oficina.application.ordemservico.port.in.DecidirOrcamentoUseCase;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/webhooks/orcamentos")
@Tag(name = "Webhook — aprovação de orçamento",
        description = "Notificações externas de aprovação/recusa. Assine o corpo com HMAC-SHA256 (WEBHOOK_SECRET)")
public class WebhookOrcamentoController {

    private final VerificadorAssinatura verificador;
    private final DecidirOrcamentoUseCase orcamento;
    private final ObjectMapper json;
    private final Validator validator;

    public WebhookOrcamentoController(VerificadorAssinatura verificador, DecidirOrcamentoUseCase orcamento,
                                      ObjectMapper json, Validator validator) {
        this.verificador = verificador;
        this.orcamento = orcamento;
        this.json = json;
        this.validator = validator;
    }

    public record NotificacaoOrcamento(
            @NotNull UUID ordemServicoId,
            @NotNull DecisaoExternaCommand.Decisao decisao,
            @Size(max = 500) String motivo) {
    }

    public record Confirmacao(UUID ordemServicoId, StatusOrdemServico status, String statusDescricao,
                              boolean jaProcessada) {
    }

    @PostMapping
    @Operation(summary = "Recebe a aprovação (APROVADO) ou recusa (RECUSADO) do orçamento enviada por sistema externo",
            description = "Idempotente: reenviar a mesma decisão responde 200 com jaProcessada=true. "
                    + "Nos erros 409, o campo codigo informa o motivo: ORCAMENTO_JA_DECIDIDO (decisão diferente da já "
                    + "registrada), ESTOQUE_INSUFICIENTE, STATUS_NAO_PERMITE ou ALTERACAO_CONCORRENTE (pode reenviar).")
    public Confirmacao receber(
            @Parameter(description = "sha256=<hex do HMAC-SHA256 do corpo>", required = true)
            @RequestHeader(name = "X-Assinatura", required = false) String assinatura,
            @RequestBody String corpo) {
        verificador.validar(corpo, assinatura);
        NotificacaoOrcamento notificacao = ler(corpo);
        ResultadoDecisaoExterna resultado = orcamento.registrarDecisaoExterna(
                new DecisaoExternaCommand(notificacao.ordemServicoId(), notificacao.decisao(), notificacao.motivo()));
        return new Confirmacao(resultado.situacao().id(), resultado.situacao().status(),
                resultado.situacao().statusDescricao(), resultado.jaProcessada());
    }

    private NotificacaoOrcamento ler(String corpo) {
        NotificacaoOrcamento notificacao;
        try {
            notificacao = json.readValue(corpo, NotificacaoOrcamento.class);
        } catch (JsonProcessingException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Corpo da notificação não é um JSON válido", e);
        }
        if (notificacao == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Corpo da notificação está vazio");
        }
        Set<ConstraintViolation<NotificacaoOrcamento>> violacoes = validator.validate(notificacao);
        if (!violacoes.isEmpty()) {
            throw new ConstraintViolationException(violacoes);
        }
        return notificacao;
    }
}
