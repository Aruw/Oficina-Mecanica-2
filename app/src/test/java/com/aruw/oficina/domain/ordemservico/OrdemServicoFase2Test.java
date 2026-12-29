package com.aruw.oficina.domain.ordemservico;

import com.aruw.oficina.domain.catalogo.Servico;
import com.aruw.oficina.domain.cliente.Cliente;
import com.aruw.oficina.domain.estoque.Peca;
import com.aruw.oficina.domain.estoque.TipoItemEstoque;
import com.aruw.oficina.domain.ordemservico.evento.OrcamentoAprovado;
import com.aruw.oficina.domain.shared.Documento;
import com.aruw.oficina.domain.shared.Placa;
import com.aruw.oficina.domain.veiculo.Veiculo;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OrdemServicoFase2Test {

    private static OrdemServico os(StatusOrdemServico status, Instant criadaEm) {
        return OrdemServico.reconstituir(new OrdemServico.Dados(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                status, null, List.of(), List.of(), null, List.of(new MudancaStatus(status, criadaEm)), criadaEm,
                null, null, null, null));
    }

    @Test
    void ordemDeAtendimentoPriorizaExecucaoEDepoisAsMaisAntigas() {
        Instant base = Instant.parse("2026-01-01T10:00:00Z");
        OrdemServico recebidaAntiga = os(StatusOrdemServico.RECEBIDA, base);
        OrdemServico recebidaNova = os(StatusOrdemServico.RECEBIDA, base.plusSeconds(60));
        OrdemServico diagnostico = os(StatusOrdemServico.EM_DIAGNOSTICO, base.plusSeconds(120));
        OrdemServico aguardando = os(StatusOrdemServico.AGUARDANDO_APROVACAO, base.plusSeconds(180));
        OrdemServico execucaoNova = os(StatusOrdemServico.EM_EXECUCAO, base.plusSeconds(240));
        OrdemServico execucaoAntiga = os(StatusOrdemServico.EM_EXECUCAO, base.minusSeconds(60));

        List<OrdemServico> fila = new ArrayList<>(List.of(recebidaNova, diagnostico, execucaoNova, recebidaAntiga,
                aguardando, execucaoAntiga));
        fila.sort(OrdemServico.ORDEM_DE_ATENDIMENTO);

        assertThat(fila).containsExactly(execucaoAntiga, execucaoNova, aguardando, diagnostico, recebidaAntiga,
                recebidaNova);
    }

    @Test
    void statusEmAndamentoExcluemFinalizadaEEntregue() {
        assertThat(StatusOrdemServico.emAndamento()).containsExactlyInAnyOrder(StatusOrdemServico.RECEBIDA,
                StatusOrdemServico.EM_DIAGNOSTICO, StatusOrdemServico.AGUARDANDO_APROVACAO,
                StatusOrdemServico.EM_EXECUCAO);
    }

    @Test
    void registraCanalDaDecisaoEIdentificaDecisaoRepetida() {
        OrdemServico os = OrdemServico.abrir(UUID.randomUUID(), UUID.randomUUID(), null);
        os.adicionarPeca(UUID.randomUUID(), "Filtro", TipoItemEstoque.PECA, BigDecimal.TEN, 2);
        UUID pecaId = os.getItensPeca().getFirst().pecaId();
        os.adicionarPeca(pecaId, "Filtro", TipoItemEstoque.PECA, BigDecimal.TEN, 3);
        assertThat(os.quantidadeDaPeca(pecaId)).isEqualTo(5);

        os.iniciarDiagnostico();
        os.gerarOrcamento();
        assertThat(os.orcamentoJaDecididoComo(SituacaoOrcamento.APROVADO)).isFalse();
        os.puxarEventos();

        os.aprovarOrcamento(CanalDecisao.NOTIFICACAO_EXTERNA);

        assertThat(os.orcamentoJaDecididoComo(SituacaoOrcamento.APROVADO)).isTrue();
        assertThat(os.getOrcamento()).get().extracting(Orcamento::canalDecisao).isEqualTo(CanalDecisao.NOTIFICACAO_EXTERNA);
        assertThat(os.puxarEventos()).filteredOn(OrcamentoAprovado.class::isInstance).singleElement()
                .extracting(e -> ((OrcamentoAprovado) e).canal()).isEqualTo(CanalDecisao.NOTIFICACAO_EXTERNA);
        assertThat(os.ultimaAtualizacao()).isEqualTo(os.getHistorico().getLast().dataHora());
    }

    @Test
    void osSemHistoricoUsaDataDeCriacaoComoUltimaAtualizacao() {
        Instant criada = Instant.parse("2026-01-01T10:00:00Z");
        OrdemServico os = OrdemServico.reconstituir(new OrdemServico.Dados(UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), StatusOrdemServico.RECEBIDA, null, List.of(), List.of(), null, List.of(), criada,
                null, null, null, null));
        assertThat(os.ultimaAtualizacao()).isEqualTo(criada);
    }

    @Test
    void demaisAgregadosSaoReconstituidosSemNovoIdentificador() {
        UUID id = UUID.randomUUID();
        Instant criado = Instant.parse("2025-05-05T12:00:00Z");

        Cliente cliente = Cliente.reconstituir(id, "Ana", Documento.of("52998224725"), "a@a.com", "11", criado);
        assertThat(cliente.getId()).isEqualTo(id);
        assertThat(cliente.getCriadoEm()).isEqualTo(criado);
        assertThat(cliente.possuiEmail()).isTrue();
        assertThat(Cliente.reconstituir(id, "Ana", Documento.of("52998224725"), " ", null, criado).possuiEmail()).isFalse();

        Veiculo veiculo = Veiculo.reconstituir(id, Placa.of("ABC1234"), "VW", "Gol", 2010, id, criado);
        assertThat(veiculo.getId()).isEqualTo(id);
        assertThat(veiculo.pertenceA(id)).isTrue();

        Servico servico = Servico.reconstituir(id, "Alinhamento", null, BigDecimal.TEN, 30, false);
        assertThat(servico.getId()).isEqualTo(id);
        assertThat(servico.isAtivo()).isFalse();

        Peca peca = Peca.reconstituir(id, "FILTRO", "Filtro", null, TipoItemEstoque.PECA, BigDecimal.ONE, 7, 2);
        assertThat(peca.getId()).isEqualTo(id);
        assertThat(peca.getQuantidadeEstoque()).isEqualTo(7);
        assertThat(Peca.normalizarCodigo(" filtro-01 ")).isEqualTo("FILTRO-01");
    }
}
