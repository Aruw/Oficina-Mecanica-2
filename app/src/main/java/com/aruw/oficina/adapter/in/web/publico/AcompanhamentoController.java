package com.aruw.oficina.adapter.in.web.publico;

import com.aruw.oficina.adapter.in.web.validation.CpfOuCnpj;
import com.aruw.oficina.application.ordemservico.OrdemServicoDetalhe;
import com.aruw.oficina.application.ordemservico.SituacaoOrdemServico;
import com.aruw.oficina.application.ordemservico.port.in.ConsultarOrdemServicoUseCase;
import com.aruw.oficina.application.ordemservico.port.in.DecidirOrcamentoUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@Validated
@RequestMapping("/api/public/ordens-servico")
@Tag(name = "Cliente — acompanhamento", description = "Consulta de status e decisão do orçamento pelo cliente (sem token, com CPF/CNPJ)")
public class AcompanhamentoController {

    private final ConsultarOrdemServicoUseCase consulta;
    private final DecidirOrcamentoUseCase orcamento;

    public AcompanhamentoController(ConsultarOrdemServicoUseCase consulta, DecidirOrcamentoUseCase orcamento) {
        this.consulta = consulta;
        this.orcamento = orcamento;
    }

    public record DecisaoRequest(@NotBlank @CpfOuCnpj String documento, @Size(max = 500) String motivo) {
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta a OS completa informando o CPF/CNPJ do titular")
    public OrdemServicoDetalhe consultar(@PathVariable UUID id, @RequestParam @NotBlank @CpfOuCnpj String documento) {
        return consulta.detalharParaCliente(id, documento);
    }

    @GetMapping("/{id}/status")
    @Operation(summary = "Consulta apenas o status atual da OS informando o CPF/CNPJ do titular")
    public SituacaoOrdemServico consultarStatus(@PathVariable UUID id,
                                                @RequestParam @NotBlank @CpfOuCnpj String documento) {
        return consulta.consultarStatusParaCliente(id, documento);
    }

    @PostMapping("/{id}/orcamento/aprovacao")
    @Operation(summary = "Cliente aprova o orçamento")
    public OrdemServicoDetalhe aprovar(@PathVariable UUID id, @Valid @RequestBody DecisaoRequest request) {
        return orcamento.aprovarPeloCliente(id, request.documento());
    }

    @PostMapping("/{id}/orcamento/rejeicao")
    @Operation(summary = "Cliente recusa o orçamento")
    public OrdemServicoDetalhe rejeitar(@PathVariable UUID id, @Valid @RequestBody DecisaoRequest request) {
        return orcamento.rejeitarPeloCliente(id, request.documento(), request.motivo());
    }
}
