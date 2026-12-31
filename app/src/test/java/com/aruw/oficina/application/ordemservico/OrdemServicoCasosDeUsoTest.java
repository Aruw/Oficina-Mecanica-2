package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.RepositoriosEmMemoria;
import com.aruw.oficina.application.estoque.BaixaEstoque;
import com.aruw.oficina.application.ordemservico.DecisaoExternaCommand.Decisao;
import com.aruw.oficina.application.ordemservico.port.out.NotificadorCliente;
import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.domain.catalogo.Servico;
import com.aruw.oficina.domain.cliente.Cliente;
import com.aruw.oficina.domain.estoque.EstoqueInsuficienteException;
import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;
import com.aruw.oficina.domain.estoque.Peca;
import com.aruw.oficina.domain.estoque.TipoItemEstoque;
import com.aruw.oficina.domain.estoque.evento.EstoqueAbaixoDoMinimo;
import com.aruw.oficina.domain.ordemservico.CanalDecisao;
import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.ordemservico.SituacaoOrcamento;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import com.aruw.oficina.domain.ordemservico.TransicaoStatusInvalidaException;
import com.aruw.oficina.domain.ordemservico.evento.OrdemServicoAberta;
import com.aruw.oficina.domain.shared.Documento;
import com.aruw.oficina.domain.shared.DomainException;
import com.aruw.oficina.domain.shared.Placa;
import com.aruw.oficina.domain.veiculo.Veiculo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrdemServicoCasosDeUsoTest {

    private static final String CPF = "52998224725";

    RepositoriosEmMemoria repo;
    List<NotificacaoStatus> notificacoes;
    AbrirOrdemServicoService abertura;
    ConsultaOrdemServicoService consulta;
    ItensOrdemServicoService itens;
    ConducaoOrdemServicoService conducao;
    DecisaoOrcamentoService decisao;
    NotificacaoClienteService notificacao;
    Cliente cliente;
    Veiculo veiculo;
    Servico servico;
    Peca peca;

    @BeforeEach
    void setUp() {
        repo = new RepositoriosEmMemoria();
        notificacoes = new ArrayList<>();
        OrdensDeServico ordens = new OrdensDeServico(repo.ordens, repo.clientes, repo.publicador);
        MontadorDetalhe montador = new MontadorDetalhe(repo.clientes, repo.veiculos);
        InclusaoItens inclusao = new InclusaoItens(repo.servicos, repo.pecas);
        BaixaEstoque baixa = new BaixaEstoque(repo.pecas, repo.movimentacoes, repo.publicador);
        NotificadorCliente notificador = notificacoes::add;

        abertura = new AbrirOrdemServicoService(repo.clientes, repo.veiculos, inclusao, ordens);
        consulta = new ConsultaOrdemServicoService(repo.ordens, ordens, montador);
        itens = new ItensOrdemServicoService(ordens, inclusao, montador);
        conducao = new ConducaoOrdemServicoService(ordens, montador);
        decisao = new DecisaoOrcamentoService(ordens, baixa, montador);
        notificacao = new NotificacaoClienteService(repo.ordens, repo.clientes, repo.veiculos, notificador);

        cliente = repo.clientes.save(new Cliente("Maria", Documento.of(CPF), "maria@email.com", null));
        veiculo = repo.veiculos.save(new Veiculo(Placa.of("ABC1D23"), "Fiat", "Uno", 2015, cliente.getId()));
        servico = repo.servicos.save(new Servico("Troca de óleo", null, new BigDecimal("80"), 40));
        peca = repo.pecas.save(new Peca("OLEO", "Óleo", null, TipoItemEstoque.INSUMO, new BigDecimal("45"), 10, 2));
    }

    private AbrirOrdemServicoCommand comando(String documento, String placa, String nome, Integer ano, int qtdPeca) {
        return new AbrirOrdemServicoCommand(
                new AbrirOrdemServicoCommand.Cliente(documento, nome, null, null),
                new AbrirOrdemServicoCommand.Veiculo(placa, "Fiat", "Uno", ano),
                "Revisão",
                List.of(new AbrirOrdemServicoCommand.ItemServico(servico.getId(), 1)),
                List.of(new AbrirOrdemServicoCommand.ItemPeca(peca.getId(), qtdPeca)));
    }

    private UUID osAguardandoAprovacao(int litros) {
        UUID id = abertura.abrir(comando(CPF, "ABC1D23", null, null, litros)).id();
        conducao.iniciarDiagnostico(id);
        conducao.gerarOrcamento(id);
        return id;
    }

    @Nested
    class Abertura {

        @Test
        void abreOsComClienteEVeiculoExistentesERetornaIdentificacao() {
            OrdemServicoDetalhe os = abertura.abrir(comando("529.982.247-25", "abc-1d23", null, null, 4));

            assertThat(os.id()).isNotNull();
            assertThat(repo.ordens.findById(os.id())).isPresent();
            assertThat(os.status()).isEqualTo(StatusOrdemServico.RECEBIDA);
            assertThat(os.cliente().documento()).isEqualTo("529.982.247-25");
            assertThat(os.veiculo().placa()).isEqualTo("ABC1D23");
            assertThat(os.valorEstimado()).isEqualByComparingTo("260.00");
            assertThat(repo.clientes.findAll()).hasSize(1);
            assertThat(repo.eventosPublicados).singleElement().isInstanceOf(OrdemServicoAberta.class);
        }

        @Test
        void cadastraClienteEVeiculoNovos() {
            OrdemServicoDetalhe os = abertura.abrir(comando("11144477735", "XYZ1234", "João", 2020, 1));
            assertThat(os.cliente().nome()).isEqualTo("João");
            assertThat(os.veiculo().ano()).isEqualTo(2020);
            assertThat(repo.clientes.findAll()).hasSize(2);
            assertThat(repo.veiculos.findAll()).hasSize(2);
        }

        @Test
        void exigeNomeDoClienteNovoEDadosDoVeiculoNovo() {
            AbrirOrdemServicoCommand semNome = comando("11144477735", "XYZ1234", null, 2020, 1);
            assertThatThrownBy(() -> abertura.abrir(semNome))
                    .isInstanceOf(RecursoNaoEncontradoException.class).hasMessageContaining("não cadastrado");
            AbrirOrdemServicoCommand semAno = comando(CPF, "XYZ1234", null, null, 1);
            assertThatThrownBy(() -> abertura.abrir(semAno)).isInstanceOf(DomainException.class);
            AbrirOrdemServicoCommand vazio = new AbrirOrdemServicoCommand(null, null, null, null, null);
            assertThatThrownBy(() -> abertura.abrir(vazio)).isInstanceOf(DomainException.class);
        }

        @Test
        void recusaVeiculoDeOutroClienteEPecaSemEstoque() {
            AbrirOrdemServicoCommand outroDono = comando("11144477735", "ABC1D23", "João", null, 1);
            assertThatThrownBy(() -> abertura.abrir(outroDono)).hasMessageContaining("outro cliente");
            AbrirOrdemServicoCommand semEstoque = comando(CPF, "ABC1D23", null, null, 11);
            assertThatThrownBy(() -> abertura.abrir(semEstoque)).isInstanceOf(EstoqueInsuficienteException.class);
        }
    }

    @Nested
    class Itens {

        @Test
        void consideraQuantidadeJaReservadaNaOs() {
            UUID id = abertura.abrir(comando(CPF, "ABC1D23", null, null, 6)).id();
            UUID idPeca = peca.getId();
            assertThatThrownBy(() -> itens.adicionarPeca(id, idPeca, 5)).isInstanceOf(EstoqueInsuficienteException.class);
            assertThat(itens.adicionarPeca(id, idPeca, 4).pecas()).hasSize(2);
        }

        @Test
        void recusaServicoInativoOuInexistente() {
            UUID id = abertura.abrir(comando(CPF, "ABC1D23", null, null, 1)).id();
            UUID idServico = servico.getId();
            servico.desativar();
            assertThatThrownBy(() -> itens.adicionarServico(id, idServico, 1)).hasMessageContaining("inativo");
            UUID inexistente = UUID.randomUUID();
            assertThatThrownBy(() -> itens.adicionarServico(id, inexistente, 1))
                    .isInstanceOf(RecursoNaoEncontradoException.class);
        }

        @Test
        void removeItens() {
            OrdemServicoDetalhe os = abertura.abrir(comando(CPF, "ABC1D23", null, null, 1));
            os = itens.removerPeca(os.id(), os.pecas().getFirst().id());
            assertThat(os.pecas()).isEmpty();
            os = itens.adicionarServico(os.id(), servico.getId(), 2);
            os = itens.removerServico(os.id(), os.servicos().getFirst().id());
            assertThat(os.servicos()).singleElement().extracting(OrdemServicoDetalhe.ItemServicoView::quantidade)
                    .isEqualTo(2);
        }
    }

    @Nested
    class CicloDeVida {

        @Test
        void aprovacaoPelaOficinaBaixaEstoqueERegistraMovimentacao() {
            UUID id = osAguardandoAprovacao(9);

            OrdemServicoDetalhe aprovada = decisao.aprovarPelaOficina(id);

            assertThat(aprovada.status()).isEqualTo(StatusOrdemServico.EM_EXECUCAO);
            assertThat(aprovada.orcamento().canalDecisao()).isEqualTo(CanalDecisao.OFICINA);
            assertThat(peca.getQuantidadeEstoque()).isEqualTo(1);
            assertThat(repo.movimentacoes.listarPorPeca(peca.getId(), 1, 20).itens())
                    .extracting(MovimentacaoEstoque::tipo).containsExactly(MovimentacaoEstoque.Tipo.SAIDA);
            assertThat(repo.eventosPublicados).hasAtLeastOneElementOfType(EstoqueAbaixoDoMinimo.class);

            assertThat(conducao.finalizar(id).status()).isEqualTo(StatusOrdemServico.FINALIZADA);
            OrdemServicoDetalhe entregue = conducao.entregar(id);
            assertThat(entregue.historico()).hasSize(6);
            assertThat(entregue.tempoExecucaoMinutos()).isNotNull();
        }

        @Test
        void semSaldoNaAprovacaoNadaMuda() {
            UUID id = osAguardandoAprovacao(2);
            peca.darBaixa(9);
            assertThatThrownBy(() -> decisao.aprovarPelaOficina(id)).isInstanceOf(EstoqueInsuficienteException.class);
            assertThat(repo.movimentacoes.findAll()).isEmpty();
        }

        @Test
        void rejeicaoPelaOficinaFinalizaSemExecucao() {
            UUID id = osAguardandoAprovacao(1);
            OrdemServicoDetalhe rejeitada = decisao.rejeitarPelaOficina(id, "Caro");
            assertThat(rejeitada.status()).isEqualTo(StatusOrdemServico.FINALIZADA);
            assertThat(rejeitada.orcamento().situacao()).isEqualTo(SituacaoOrcamento.REJEITADO);
            assertThat(peca.getQuantidadeEstoque()).isEqualTo(10);
        }
    }

    @Nested
    class AcompanhamentoPeloCliente {

        @Test
        void consultaStatusEAprovaComDocumentoDoTitular() {
            UUID id = osAguardandoAprovacao(1);
            SituacaoOrdemServico situacao = consulta.consultarStatusParaCliente(id, "529.982.247-25");
            assertThat(situacao.status()).isEqualTo(StatusOrdemServico.AGUARDANDO_APROVACAO);
            assertThat(situacao.statusDescricao()).isEqualTo("Aguardando aprovação");
            assertThat(situacao.historico()).hasSize(3);
            assertThat(consulta.detalharParaCliente(id, CPF).veiculo().placa()).isEqualTo("ABC1D23");

            OrdemServicoDetalhe aprovada = decisao.aprovarPeloCliente(id, CPF);
            assertThat(aprovada.orcamento().canalDecisao()).isEqualTo(CanalDecisao.CLIENTE);
        }

        @Test
        void clienteRecusaOrcamento() {
            UUID id = osAguardandoAprovacao(1);
            assertThat(decisao.rejeitarPeloCliente(id, CPF, "Sem verba").orcamento().observacao()).isEqualTo("Sem verba");
        }

        @Test
        void documentoDeOutraPessoaNaoEnxergaOs() {
            UUID id = osAguardandoAprovacao(1);
            assertThatThrownBy(() -> consulta.consultarStatusParaCliente(id, "11144477735"))
                    .isInstanceOf(RecursoNaoEncontradoException.class);
            assertThatThrownBy(() -> decisao.aprovarPeloCliente(id, "11144477735"))
                    .isInstanceOf(RecursoNaoEncontradoException.class);
        }
    }

    @Nested
    class NotificacaoExterna {

        @Test
        void aprovacaoExternaEhIdempotente() {
            UUID id = osAguardandoAprovacao(3);
            DecisaoExternaCommand aprovar = new DecisaoExternaCommand(id, Decisao.APROVADO, null);

            ResultadoDecisaoExterna primeira = decisao.registrarDecisaoExterna(aprovar);
            ResultadoDecisaoExterna repetida = decisao.registrarDecisaoExterna(aprovar);

            assertThat(primeira.jaProcessada()).isFalse();
            assertThat(primeira.situacao().status()).isEqualTo(StatusOrdemServico.EM_EXECUCAO);
            assertThat(repetida.jaProcessada()).isTrue();
            assertThat(peca.getQuantidadeEstoque()).isEqualTo(7);
            assertThat(repo.ordens.obter(id).getOrcamento()).get()
                    .extracting(o -> o.canalDecisao()).isEqualTo(CanalDecisao.NOTIFICACAO_EXTERNA);
        }

        @Test
        void recusaExternaFinalizaEDecisaoConflitanteFalha() {
            UUID id = osAguardandoAprovacao(1);
            ResultadoDecisaoExterna recusa = decisao.registrarDecisaoExterna(
                    new DecisaoExternaCommand(id, Decisao.RECUSADO, "Preço"));
            assertThat(recusa.situacao().status()).isEqualTo(StatusOrdemServico.FINALIZADA);

            DecisaoExternaCommand conflitante = new DecisaoExternaCommand(id, Decisao.APROVADO, null);
            assertThatThrownBy(() -> decisao.registrarDecisaoExterna(conflitante))
                    .isInstanceOf(TransicaoStatusInvalidaException.class);
        }

        @Test
        void osInexistente() {
            DecisaoExternaCommand comando = new DecisaoExternaCommand(UUID.randomUUID(), Decisao.APROVADO, null);
            assertThatThrownBy(() -> decisao.registrarDecisaoExterna(comando))
                    .isInstanceOf(RecursoNaoEncontradoException.class);
        }
    }

    @Nested
    class Consultas {

        @Test
        void filaDeAtendimentoOrdenaPorPrioridadeEMaisAntigasEExcluiEncerradas() throws InterruptedException {
            UUID recebidaAntiga = abrirOs("AAA1A11");
            UUID emExecucao = abrirOs("BBB1B11");
            UUID emDiagnostico = abrirOs("CCC1C11");
            UUID finalizada = abrirOs("DDD1D11");
            UUID aguardando = abrirOs("EEE1E11");
            UUID recebidaNova = abrirOs("FFF1F11");

            conducao.iniciarDiagnostico(emExecucao);
            conducao.gerarOrcamento(emExecucao);
            decisao.aprovarPelaOficina(emExecucao);
            conducao.iniciarDiagnostico(emDiagnostico);
            conducao.iniciarDiagnostico(finalizada);
            conducao.gerarOrcamento(finalizada);
            decisao.rejeitarPelaOficina(finalizada, null);
            conducao.iniciarDiagnostico(aguardando);
            conducao.gerarOrcamento(aguardando);

            assertThat(consulta.listarFilaDeAtendimento(null, 1, 20).itens()).extracting(OrdemServicoResumo::id)
                    .containsExactly(emExecucao, aguardando, emDiagnostico, recebidaAntiga, recebidaNova);
            assertThat(consulta.listarFilaDeAtendimento(StatusOrdemServico.RECEBIDA, 1, 20).itens())
                    .extracting(OrdemServicoResumo::id)
                    .containsExactly(recebidaAntiga, recebidaNova);
            assertThat(consulta.listarFilaDeAtendimento(StatusOrdemServico.FINALIZADA, 1, 20).itens()).isEmpty();
            assertThat(repo.ordens.findById(finalizada)).isPresent();
        }

        @Test
        void filaDeAtendimentoEDivididaEmPaginas() throws InterruptedException {
            UUID primeira = abrirOs("AAA1A11");
            UUID segunda = abrirOs("BBB1B11");
            UUID terceira = abrirOs("CCC1C11");

            var pagina1 = consulta.listarFilaDeAtendimento(null, 1, 2);
            var pagina2 = consulta.listarFilaDeAtendimento(null, 2, 2);

            assertThat(pagina1.itens()).extracting(OrdemServicoResumo::id).containsExactly(primeira, segunda);
            assertThat(pagina2.itens()).extracting(OrdemServicoResumo::id).containsExactly(terceira);
            assertThat(pagina1.totalItens()).isEqualTo(3);
            assertThat(pagina1.totalPaginas()).isEqualTo(2);
            assertThat(consulta.listarFilaDeAtendimento(null, 3, 2).itens()).isEmpty();
            assertThat(consulta.listarFilaDeAtendimento(StatusOrdemServico.ENTREGUE, 1, 2).totalPaginas()).isZero();
        }

        private UUID abrirOs(String placa) throws InterruptedException {
            Thread.sleep(20);
            return abertura.abrir(comando(CPF, placa, null, 2020, 1)).id();
        }

        @Test
        void detalhaEConsultaStatus() {
            UUID id = osAguardandoAprovacao(1);
            assertThat(consulta.detalhar(id).orcamento().valorTotal()).isEqualByComparingTo("125.00");
            assertThat(consulta.consultarStatus(id).atualizadoEm()).isNotNull();
            UUID inexistente = UUID.randomUUID();
            assertThatThrownBy(() -> consulta.detalhar(inexistente)).isInstanceOf(RecursoNaoEncontradoException.class);
        }
    }

    @Nested
    class Notificacao {

        @Test
        void enviaOValorQuandoAguardaAprovacao() {
            UUID id = osAguardandoAprovacao(1);
            notificacao.notificarStatus(id, StatusOrdemServico.AGUARDANDO_APROVACAO);
            assertThat(notificacoes).singleElement().satisfies(n -> {
                assertThat(n.email()).isEqualTo("maria@email.com");
                assertThat(n.placa()).isEqualTo("ABC1D23");
                assertThat(n.aguardaAprovacao()).isTrue();
                assertThat(n.valorOrcamento()).isEqualByComparingTo("125.00");
                assertThat(n.statusDescricao()).isEqualTo("Aguardando aprovação");
            });
        }

        @Test
        void avisaOStatusDaMudancaMesmoQueAOsJaTenhaAvancado() {
            UUID id = osAguardandoAprovacao(1);
            decisao.aprovarPelaOficina(id);

            notificacao.notificarStatus(id, StatusOrdemServico.EM_DIAGNOSTICO);
            notificacao.notificarStatus(id, StatusOrdemServico.AGUARDANDO_APROVACAO);

            assertThat(notificacoes).extracting(NotificacaoStatus::status)
                    .containsExactly(StatusOrdemServico.EM_DIAGNOSTICO, StatusOrdemServico.AGUARDANDO_APROVACAO);
            assertThat(notificacoes.getFirst().valorOrcamento()).isNull();
            assertThat(notificacoes.getLast().valorOrcamento()).isEqualByComparingTo("125.00");
        }

        @Test
        void naoEnviaValorForaDaAprovacaoNemParaClienteSemEmail() {
            UUID id = abertura.abrir(comando(CPF, "ABC1D23", null, null, 1)).id();
            notificacao.notificarStatus(id, StatusOrdemServico.RECEBIDA);
            assertThat(notificacoes.getFirst().valorOrcamento()).isNull();

            UUID semEmail = abertura.abrir(comando("11144477735", "XYZ1234", "Sem Email", 2020, 1)).id();
            notificacao.notificarStatus(semEmail, StatusOrdemServico.RECEBIDA);
            assertThat(notificacoes).hasSize(1);
        }
    }

    @Test
    void reconstituicaoPreservaEstado() {
        UUID id = osAguardandoAprovacao(1);
        OrdemServico original = repo.ordens.obter(id);
        OrdemServico copia = OrdemServico.reconstituir(new OrdemServico.Dados(original.getId(), original.getClienteId(),
                original.getVeiculoId(), original.getStatus(), original.getDescricaoProblema(),
                original.getItensServico(), original.getItensPeca(), original.getOrcamento().orElse(null),
                original.getHistorico(), original.getCriadaEm(), original.getDiagnosticoIniciadoEm(),
                original.getExecucaoIniciadaEm(), original.getFinalizadaEm(), original.getEntregueEm()));
        assertThat(copia).usingRecursiveComparison().ignoringFields("eventos").isEqualTo(original);
        assertThat(copia.eventosPendentes()).isEmpty();
    }
}
