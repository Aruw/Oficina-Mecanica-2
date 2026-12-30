package com.aruw.oficina.domain.ordemservico;

import com.aruw.oficina.domain.estoque.TipoItemEstoque;
import com.aruw.oficina.domain.ordemservico.evento.OrcamentoAprovado;
import com.aruw.oficina.domain.ordemservico.evento.OrcamentoGerado;
import com.aruw.oficina.domain.ordemservico.evento.OrcamentoRejeitado;
import com.aruw.oficina.domain.ordemservico.evento.OrdemServicoAberta;
import com.aruw.oficina.domain.ordemservico.evento.StatusOrdemServicoAlterado;
import com.aruw.oficina.domain.shared.AggregateRoot;
import com.aruw.oficina.domain.shared.DomainException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class OrdemServico extends AggregateRoot {

    public static final Comparator<OrdemServico> ORDEM_DE_ATENDIMENTO =
            Comparator.comparingInt((OrdemServico os) -> os.getStatus().prioridade())
                    .thenComparing(OrdemServico::getCriadaEm);

    private final UUID id;
    private final UUID clienteId;
    private final UUID veiculoId;
    private final String descricaoProblema;
    private final Instant criadaEm;
    private final List<ItemServico> itensServico = new ArrayList<>();
    private final List<ItemPeca> itensPeca = new ArrayList<>();
    private final List<MudancaStatus> historico = new ArrayList<>();
    private StatusOrdemServico status;
    private Orcamento orcamento;
    private Instant diagnosticoIniciadoEm;
    private Instant execucaoIniciadaEm;
    private Instant finalizadaEm;
    private Instant entregueEm;

    private OrdemServico(UUID id, UUID clienteId, UUID veiculoId, String descricaoProblema, Instant criadaEm) {
        if (clienteId == null || veiculoId == null) {
            throw new DomainException("Ordem de serviço exige cliente e veículo");
        }
        this.id = id;
        this.clienteId = clienteId;
        this.veiculoId = veiculoId;
        this.descricaoProblema = descricaoProblema;
        this.criadaEm = criadaEm;
    }

    public static OrdemServico abrir(UUID clienteId, UUID veiculoId, String descricaoProblema) {
        OrdemServico os = new OrdemServico(UUID.randomUUID(), clienteId, veiculoId, descricaoProblema, Instant.now());
        os.status = StatusOrdemServico.RECEBIDA;
        os.historico.add(new MudancaStatus(os.status, os.criadaEm));
        os.registrarEvento(new OrdemServicoAberta(os.id, clienteId, veiculoId, os.criadaEm));
        return os;
    }

    public static OrdemServico reconstituir(Dados dados) {
        OrdemServico os = new OrdemServico(dados.id(), dados.clienteId(), dados.veiculoId(), dados.descricaoProblema(),
                dados.criadaEm());
        os.status = dados.status();
        os.orcamento = dados.orcamento();
        os.diagnosticoIniciadoEm = dados.diagnosticoIniciadoEm();
        os.execucaoIniciadaEm = dados.execucaoIniciadaEm();
        os.finalizadaEm = dados.finalizadaEm();
        os.entregueEm = dados.entregueEm();
        os.itensServico.addAll(dados.itensServico());
        os.itensPeca.addAll(dados.itensPeca());
        os.historico.addAll(dados.historico());
        return os;
    }

    public record Dados(UUID id, UUID clienteId, UUID veiculoId, StatusOrdemServico status, String descricaoProblema,
                        List<ItemServico> itensServico, List<ItemPeca> itensPeca, Orcamento orcamento,
                        List<MudancaStatus> historico, Instant criadaEm, Instant diagnosticoIniciadoEm,
                        Instant execucaoIniciadaEm, Instant finalizadaEm, Instant entregueEm) {
    }

    public ItemServico adicionarServico(UUID servicoId, String nome, BigDecimal preco, int quantidade) {
        exigirItensEditaveis();
        ItemServico item = ItemServico.novo(servicoId, nome, preco, quantidade);
        itensServico.add(item);
        return item;
    }

    public ItemPeca adicionarPeca(UUID pecaId, String nome, TipoItemEstoque tipo, BigDecimal precoUnitario, int quantidade) {
        exigirItensEditaveis();
        ItemPeca item = ItemPeca.novo(pecaId, nome, tipo, precoUnitario, quantidade);
        itensPeca.add(item);
        return item;
    }

    public void removerItemServico(UUID itemId) {
        exigirItensEditaveis();
        if (!itensServico.removeIf(i -> i.id().equals(itemId))) {
            throw new DomainException("Item de serviço não encontrado na OS");
        }
    }

    public void removerItemPeca(UUID itemId) {
        exigirItensEditaveis();
        if (!itensPeca.removeIf(i -> i.id().equals(itemId))) {
            throw new DomainException("Item de peça/insumo não encontrado na OS");
        }
    }

    public long quantidadeDaPeca(UUID pecaId) {
        return itensPeca.stream().filter(i -> i.pecaId().equals(pecaId)).mapToLong(ItemPeca::quantidade).sum();
    }

    private void exigirItensEditaveis() {
        if (!status.permiteAlterarItens()) {
            throw new DomainException("Itens só podem ser alterados com a OS Recebida ou Em diagnóstico (status atual: "
                    + status.getDescricao() + ")");
        }
    }

    public BigDecimal calcularValorServicos() {
        return itensServico.stream().map(ItemServico::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal calcularValorPecas() {
        return itensPeca.stream().map(ItemPeca::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal calcularValorTotal() {
        return calcularValorServicos().add(calcularValorPecas());
    }

    public void iniciarDiagnostico() {
        alterarStatus(StatusOrdemServico.EM_DIAGNOSTICO);
        this.diagnosticoIniciadoEm = Instant.now();
    }

    public Orcamento gerarOrcamento() {
        if (itensServico.isEmpty() && itensPeca.isEmpty()) {
            throw new DomainException("Inclua ao menos um serviço ou peça antes de gerar o orçamento");
        }
        alterarStatus(StatusOrdemServico.AGUARDANDO_APROVACAO);
        this.orcamento = Orcamento.gerar(calcularValorServicos(), calcularValorPecas());
        registrarEvento(new OrcamentoGerado(id, clienteId, orcamento.valorTotal(), Instant.now()));
        return orcamento;
    }

    public void aprovarOrcamento(CanalDecisao canal) {
        exigirOrcamentoAguardandoDecisao();
        this.orcamento = orcamento.aprovar(canal);
        alterarStatus(StatusOrdemServico.EM_EXECUCAO);
        this.execucaoIniciadaEm = Instant.now();
        registrarEvento(new OrcamentoAprovado(id, clienteId, orcamento.valorTotal(), canal, Instant.now()));
    }

    public void rejeitarOrcamento(String motivo, CanalDecisao canal) {
        exigirOrcamentoAguardandoDecisao();
        this.orcamento = orcamento.rejeitar(motivo, canal);
        alterarStatus(StatusOrdemServico.FINALIZADA);
        this.finalizadaEm = Instant.now();
        registrarEvento(new OrcamentoRejeitado(id, clienteId, motivo, canal, Instant.now()));
    }

    public boolean orcamentoJaDecididoComo(SituacaoOrcamento situacao) {
        return orcamento != null && orcamento.situacao() == situacao;
    }

    private void exigirOrcamentoAguardandoDecisao() {
        if (orcamento != null && !orcamento.isPendente()) {
            throw new OrcamentoJaDecididoException(orcamento.situacao());
        }
        if (status != StatusOrdemServico.AGUARDANDO_APROVACAO || orcamento == null) {
            throw new TransicaoStatusInvalidaException("Não há orçamento aguardando aprovação nesta OS (status atual: "
                    + status.getDescricao() + ")");
        }
    }

    public void finalizar() {
        alterarStatus(StatusOrdemServico.FINALIZADA);
        this.finalizadaEm = Instant.now();
    }

    public void entregar() {
        alterarStatus(StatusOrdemServico.ENTREGUE);
        this.entregueEm = Instant.now();
    }

    private void alterarStatus(StatusOrdemServico novo) {
        if (!status.podeTransitarPara(novo)) {
            throw new TransicaoStatusInvalidaException(status, novo);
        }
        StatusOrdemServico anterior = this.status;
        this.status = novo;
        Instant agora = Instant.now();
        historico.add(new MudancaStatus(novo, agora));
        registrarEvento(new StatusOrdemServicoAlterado(id, clienteId, anterior, novo, agora));
    }

    public Optional<Duration> tempoExecucao() {
        if (execucaoIniciadaEm == null || finalizadaEm == null) {
            return Optional.empty();
        }
        return Optional.of(Duration.between(execucaoIniciadaEm, finalizadaEm));
    }

    public Instant ultimaAtualizacao() {
        return historico.isEmpty() ? criadaEm : historico.getLast().dataHora();
    }

    public boolean pertenceAoCliente(UUID clienteId) {
        return this.clienteId.equals(clienteId);
    }

    public UUID getId() {
        return id;
    }

    public UUID getClienteId() {
        return clienteId;
    }

    public UUID getVeiculoId() {
        return veiculoId;
    }

    public StatusOrdemServico getStatus() {
        return status;
    }

    public String getDescricaoProblema() {
        return descricaoProblema;
    }

    public List<ItemServico> getItensServico() {
        return Collections.unmodifiableList(itensServico);
    }

    public List<ItemPeca> getItensPeca() {
        return Collections.unmodifiableList(itensPeca);
    }

    public Optional<Orcamento> getOrcamento() {
        return Optional.ofNullable(orcamento);
    }

    public List<MudancaStatus> getHistorico() {
        return Collections.unmodifiableList(historico);
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }

    public Instant getDiagnosticoIniciadoEm() {
        return diagnosticoIniciadoEm;
    }

    public Instant getExecucaoIniciadaEm() {
        return execucaoIniciadaEm;
    }

    public Instant getFinalizadaEm() {
        return finalizadaEm;
    }

    public Instant getEntregueEm() {
        return entregueEm;
    }
}
