package com.aruw.oficina.adapter.in.web.ordemservico;

import com.aruw.oficina.adapter.in.web.ordemservico.AbrirOrdemServicoRequest.ItemPecaRequest;
import com.aruw.oficina.adapter.in.web.ordemservico.AbrirOrdemServicoRequest.ItemServicoRequest;
import com.aruw.oficina.application.ordemservico.OrdemServicoDetalhe;
import com.aruw.oficina.application.ordemservico.OrdemServicoResumo;
import com.aruw.oficina.application.ordemservico.SituacaoOrdemServico;
import com.aruw.oficina.application.ordemservico.TempoMedioExecucao;
import com.aruw.oficina.application.ordemservico.port.in.AbrirOrdemServicoUseCase;
import com.aruw.oficina.application.ordemservico.port.in.ConduzirOrdemServicoUseCase;
import com.aruw.oficina.application.ordemservico.port.in.ConsultarMetricasUseCase;
import com.aruw.oficina.application.ordemservico.port.in.ConsultarOrdemServicoUseCase;
import com.aruw.oficina.application.ordemservico.port.in.DecidirOrcamentoUseCase;
import com.aruw.oficina.application.ordemservico.port.in.GerenciarItensOrdemServicoUseCase;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.UUID;

@RestController
@Validated
@RequestMapping("/api/admin/ordens-servico")
@Tag(name = "Ordens de Serviço", description = "Abertura, consulta, itens, orçamento e ciclo de vida da OS")
@SecurityRequirement(name = "bearerAuth")
public class OrdemServicoController {

    private final AbrirOrdemServicoUseCase abertura;
    private final ConsultarOrdemServicoUseCase consulta;
    private final GerenciarItensOrdemServicoUseCase itens;
    private final ConduzirOrdemServicoUseCase conducao;
    private final DecidirOrcamentoUseCase orcamento;
    private final ConsultarMetricasUseCase metricas;

    public OrdemServicoController(AbrirOrdemServicoUseCase abertura, ConsultarOrdemServicoUseCase consulta,
                                  GerenciarItensOrdemServicoUseCase itens, ConduzirOrdemServicoUseCase conducao,
                                  DecidirOrcamentoUseCase orcamento, ConsultarMetricasUseCase metricas) {
        this.abertura = abertura;
        this.consulta = consulta;
        this.itens = itens;
        this.conducao = conducao;
        this.orcamento = orcamento;
        this.metricas = metricas;
    }

    public record RejeicaoRequest(@Size(max = 500) String motivo) {
    }

    @PostMapping
    @Operation(summary = "Abre OS com dados do cliente, veículo, serviços e peças; retorna a identificação única (id)",
            description = "Cliente (CPF/CNPJ) e veículo (placa) são cadastrados no ato se ainda não existirem.")
    public ResponseEntity<OrdemServicoDetalhe> abrir(@Valid @RequestBody AbrirOrdemServicoRequest request) {
        OrdemServicoDetalhe os = abertura.abrir(request.toCommand());
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(os.id()).toUri();
        return ResponseEntity.created(location).body(os);
    }

    @GetMapping
    @Operation(summary = "Fila de atendimento: OS em andamento por prioridade (Em execução > Aguardando aprovação > "
            + "Em diagnóstico > Recebida) e mais antigas primeiro; Finalizadas e Entregues não aparecem",
            description = "Paginada. Os totais vêm nos cabeçalhos X-Total-Count (OS na fila) e X-Total-Pages (páginas).")
    public ResponseEntity<List<OrdemServicoResumo>> listar(
            @RequestParam(required = false) StatusOrdemServico status,
            @Parameter(description = "Número da página, a partir de 1")
            @RequestParam(defaultValue = "1") @Min(1) @Max(1_000_000) int pagina,
            @Parameter(description = "OS por página, até 100")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
        Pagina<OrdemServicoResumo> fila = consulta.listarFilaDeAtendimento(status, pagina, tamanho);
        return ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(fila.totalItens()))
                .header("X-Total-Pages", String.valueOf(fila.totalPaginas()))
                .body(fila.itens());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalha OS com itens, orçamento e histórico de status")
    public OrdemServicoDetalhe detalhar(@PathVariable UUID id) {
        return consulta.detalhar(id);
    }

    @GetMapping("/{id}/status")
    @Operation(summary = "Consulta o status atual da OS (Recebida, Em diagnóstico, Aguardando aprovação, Em execução, "
            + "Finalizada, Entregue) e o histórico")
    public SituacaoOrdemServico consultarStatus(@PathVariable UUID id) {
        return consulta.consultarStatus(id);
    }

    @PostMapping("/{id}/servicos")
    @Operation(summary = "Inclui serviço na OS (Recebida ou Em diagnóstico)")
    public OrdemServicoDetalhe adicionarServico(@PathVariable UUID id, @Valid @RequestBody ItemServicoRequest request) {
        return itens.adicionarServico(id, request.servicoId(), request.quantidadeOuUm());
    }

    @DeleteMapping("/{id}/servicos/{itemId}")
    @Operation(summary = "Remove serviço da OS")
    public OrdemServicoDetalhe removerServico(@PathVariable UUID id, @PathVariable UUID itemId) {
        return itens.removerServico(id, itemId);
    }

    @PostMapping("/{id}/pecas")
    @Operation(summary = "Inclui peça ou insumo na OS (verifica disponibilidade em estoque)")
    public OrdemServicoDetalhe adicionarPeca(@PathVariable UUID id, @Valid @RequestBody ItemPecaRequest request) {
        return itens.adicionarPeca(id, request.pecaId(), request.quantidade());
    }

    @DeleteMapping("/{id}/pecas/{itemId}")
    @Operation(summary = "Remove peça ou insumo da OS")
    public OrdemServicoDetalhe removerPeca(@PathVariable UUID id, @PathVariable UUID itemId) {
        return itens.removerPeca(id, itemId);
    }

    @PostMapping("/{id}/diagnostico")
    @Operation(summary = "Inicia o diagnóstico (Recebida → Em diagnóstico)")
    public OrdemServicoDetalhe iniciarDiagnostico(@PathVariable UUID id) {
        return conducao.iniciarDiagnostico(id);
    }

    @PostMapping("/{id}/orcamento")
    @Operation(summary = "Gera o orçamento e envia ao cliente (Em diagnóstico → Aguardando aprovação)")
    public OrdemServicoDetalhe gerarOrcamento(@PathVariable UUID id) {
        return conducao.gerarOrcamento(id);
    }

    @PostMapping("/{id}/orcamento/aprovacao")
    @Operation(summary = "Registra a aprovação do orçamento informada à oficina e baixa o estoque (→ Em execução)")
    public OrdemServicoDetalhe aprovarOrcamento(@PathVariable UUID id) {
        return orcamento.aprovarPelaOficina(id);
    }

    @PostMapping("/{id}/orcamento/rejeicao")
    @Operation(summary = "Registra a recusa do orçamento informada à oficina (→ Finalizada, sem execução)")
    public OrdemServicoDetalhe rejeitarOrcamento(@PathVariable UUID id,
                                                 @Valid @RequestBody(required = false) RejeicaoRequest request) {
        return orcamento.rejeitarPelaOficina(id, request == null ? null : request.motivo());
    }

    @PostMapping("/{id}/finalizacao")
    @Operation(summary = "Finaliza a execução (Em execução → Finalizada)")
    public OrdemServicoDetalhe finalizar(@PathVariable UUID id) {
        return conducao.finalizar(id);
    }

    @PostMapping("/{id}/entrega")
    @Operation(summary = "Registra a entrega do veículo (Finalizada → Entregue)")
    public OrdemServicoDetalhe entregar(@PathVariable UUID id) {
        return conducao.entregar(id);
    }

    @GetMapping("/metricas/tempo-medio-execucao")
    @Operation(summary = "Tempo médio de execução das OS (geral e por serviço)")
    public TempoMedioExecucao tempoMedioExecucao() {
        return metricas.tempoMedioExecucao();
    }
}
