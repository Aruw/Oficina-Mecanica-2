package com.aruw.oficina.adapter.out.persistence.entity;

import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "ordens_servico")
public class OrdemServicoEntity {

    @Id
    private UUID id;

    @Column(name = "cliente_id", nullable = false)
    private UUID clienteId;

    @Column(name = "veiculo_id", nullable = false)
    private UUID veiculoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private StatusOrdemServico status;

    @Column(name = "descricao_problema", length = 1000)
    private String descricaoProblema;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "ordem_servico_id", nullable = false)
    private List<ItemServicoEntity> itensServico = new ArrayList<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "ordem_servico_id", nullable = false)
    private List<ItemPecaEntity> itensPeca = new ArrayList<>();

    @Embedded
    private OrcamentoEmbeddable orcamento;

    @ElementCollection
    @CollectionTable(name = "os_historico_status", joinColumns = @JoinColumn(name = "ordem_servico_id"))
    @OrderBy("dataHora ASC")
    private List<MudancaStatusEmbeddable> historico = new ArrayList<>();

    @Column(name = "criada_em", nullable = false)
    private Instant criadaEm;

    @Column(name = "diagnostico_iniciado_em")
    private Instant diagnosticoIniciadoEm;

    @Column(name = "execucao_iniciada_em")
    private Instant execucaoIniciadaEm;

    @Column(name = "finalizada_em")
    private Instant finalizadaEm;

    @Column(name = "entregue_em")
    private Instant entregueEm;

    @Version
    private Long versao;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getClienteId() {
        return clienteId;
    }

    public void setClienteId(UUID clienteId) {
        this.clienteId = clienteId;
    }

    public UUID getVeiculoId() {
        return veiculoId;
    }

    public void setVeiculoId(UUID veiculoId) {
        this.veiculoId = veiculoId;
    }

    public StatusOrdemServico getStatus() {
        return status;
    }

    public void setStatus(StatusOrdemServico status) {
        this.status = status;
    }

    public String getDescricaoProblema() {
        return descricaoProblema;
    }

    public void setDescricaoProblema(String descricaoProblema) {
        this.descricaoProblema = descricaoProblema;
    }

    public List<ItemServicoEntity> getItensServico() {
        return itensServico;
    }

    public List<ItemPecaEntity> getItensPeca() {
        return itensPeca;
    }

    public OrcamentoEmbeddable getOrcamento() {
        return orcamento;
    }

    public void setOrcamento(OrcamentoEmbeddable orcamento) {
        this.orcamento = orcamento;
    }

    public List<MudancaStatusEmbeddable> getHistorico() {
        return historico;
    }

    public Instant getCriadaEm() {
        return criadaEm;
    }

    public void setCriadaEm(Instant criadaEm) {
        this.criadaEm = criadaEm;
    }

    public Instant getDiagnosticoIniciadoEm() {
        return diagnosticoIniciadoEm;
    }

    public void setDiagnosticoIniciadoEm(Instant diagnosticoIniciadoEm) {
        this.diagnosticoIniciadoEm = diagnosticoIniciadoEm;
    }

    public Instant getExecucaoIniciadaEm() {
        return execucaoIniciadaEm;
    }

    public void setExecucaoIniciadaEm(Instant execucaoIniciadaEm) {
        this.execucaoIniciadaEm = execucaoIniciadaEm;
    }

    public Instant getFinalizadaEm() {
        return finalizadaEm;
    }

    public void setFinalizadaEm(Instant finalizadaEm) {
        this.finalizadaEm = finalizadaEm;
    }

    public Instant getEntregueEm() {
        return entregueEm;
    }

    public void setEntregueEm(Instant entregueEm) {
        this.entregueEm = entregueEm;
    }

    public Long getVersao() {
        return versao;
    }
}
