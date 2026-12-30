package com.aruw.oficina.application;

import com.aruw.oficina.application.catalogo.ServicoCommand;
import com.aruw.oficina.application.catalogo.port.out.ServicoRepository;
import com.aruw.oficina.application.catalogo.ServicoService;
import com.aruw.oficina.application.cliente.ClienteCommand;
import com.aruw.oficina.application.cliente.ClienteService;
import com.aruw.oficina.application.cliente.port.out.ClienteRepository;
import com.aruw.oficina.application.estoque.PecaCommand;
import com.aruw.oficina.application.estoque.PecaService;
import com.aruw.oficina.application.estoque.port.out.MovimentacaoEstoqueRepository;
import com.aruw.oficina.application.estoque.port.out.PecaRepository;
import com.aruw.oficina.application.ordemservico.port.out.OrdemServicoRepository;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.application.veiculo.VeiculoCommand;
import com.aruw.oficina.application.veiculo.VeiculoService;
import com.aruw.oficina.application.veiculo.port.out.VeiculoRepository;
import com.aruw.oficina.domain.catalogo.Servico;
import com.aruw.oficina.domain.cliente.Cliente;
import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;
import com.aruw.oficina.domain.estoque.Peca;
import com.aruw.oficina.domain.estoque.TipoItemEstoque;
import com.aruw.oficina.domain.shared.Documento;
import com.aruw.oficina.domain.shared.DomainException;
import com.aruw.oficina.domain.shared.Placa;
import com.aruw.oficina.domain.veiculo.Veiculo;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CadastrosServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) ClienteRepository clientes;
    @Mock(answer = Answers.CALLS_REAL_METHODS) VeiculoRepository veiculos;
    @Mock(answer = Answers.CALLS_REAL_METHODS) OrdemServicoRepository ordens;
    @Mock(answer = Answers.CALLS_REAL_METHODS) ServicoRepository servicos;
    @Mock(answer = Answers.CALLS_REAL_METHODS) PecaRepository pecas;
    @Mock MovimentacaoEstoqueRepository movimentacoes;

    @SafeVarargs
    private static <T> Pagina<T> pagina(T... itens) {
        return new Pagina<>(List.of(itens), 1, 20, itens.length);
    }

    @Nested
    class Clientes {

        ClienteService service() {
            when(clientes.save(any())).thenAnswer(i -> i.getArgument(0));
            return new ClienteService(clientes, veiculos, ordens);
        }

        @Test
        void criaAtualizaBuscaERemove() {
            ClienteService service = service();
            Cliente criado = service.criar(new ClienteCommand("Ana", "529.982.247-25", "a@a.com", null));
            assertThat(criado.getDocumento().getValor()).isEqualTo("52998224725");

            when(clientes.findById(criado.getId())).thenReturn(Optional.of(criado));
            when(clientes.findByDocumentoValor("52998224725")).thenReturn(Optional.of(criado));
            when(clientes.listar(1, 20)).thenReturn(pagina(criado));

            assertThat(service.atualizar(criado.getId(), new ClienteCommand("Ana Maria", null, null, "1199")).getNome())
                    .isEqualTo("Ana Maria");
            assertThat(service.buscarPorDocumento("529.982.247-25")).isSameAs(criado);
            assertThat(service.listar(1, 20).itens()).containsExactly(criado);

            service.remover(criado.getId());
            verify(clientes).delete(criado);
        }

        @Test
        void naoDuplicaDocumento() {
            when(clientes.existsByDocumentoValor("52998224725")).thenReturn(true);
            ClienteService service = service();
            ClienteCommand duplicado = new ClienteCommand("Ana", "52998224725", null, null);
            assertThatThrownBy(() -> service.criar(duplicado))
                    .isInstanceOf(DomainException.class);
        }

        @Test
        void naoRemoveClienteComVinculos() {
            Cliente cliente = new Cliente("Ana", Documento.of("52998224725"), null, null);
            when(clientes.findById(cliente.getId())).thenReturn(Optional.of(cliente));
            when(veiculos.existsByClienteId(cliente.getId())).thenReturn(true);
            ClienteService service = service();
            UUID idCliente = cliente.getId();
            assertThatThrownBy(() -> service.remover(idCliente)).isInstanceOf(DomainException.class);
            verify(clientes, never()).delete(any());
        }

        @Test
        void clienteInexistente() {
            ClienteService service = service();
            UUID id = UUID.randomUUID();
            assertThatThrownBy(() -> service.buscar(id)).isInstanceOf(RecursoNaoEncontradoException.class);
            assertThatThrownBy(() -> service.buscarPorDocumento("11144477735")).isInstanceOf(RecursoNaoEncontradoException.class);
        }
    }

    @Nested
    class Veiculos {

        final Cliente dono = new Cliente("Ana", Documento.of("52998224725"), null, null);

        VeiculoService service() {
            when(veiculos.save(any())).thenAnswer(i -> i.getArgument(0));
            when(clientes.findById(dono.getId())).thenReturn(Optional.of(dono));
            return new VeiculoService(veiculos, clientes, ordens);
        }

        @Test
        void criaAtualizaListaERemove() {
            VeiculoService service = service();
            Veiculo v = service.criar(new VeiculoCommand("abc-1234", "VW", "Gol", 2010, dono.getId()));
            when(veiculos.findById(v.getId())).thenReturn(Optional.of(v));
            when(veiculos.listar(1, 20)).thenReturn(pagina(v));
            when(veiculos.listarPorCliente(dono.getId(), 1, 20)).thenReturn(pagina(v));

            assertThat(service.atualizar(v.getId(), new VeiculoCommand("ABC1234", "VW", "Gol G5", 2011, dono.getId())).getModelo())
                    .isEqualTo("Gol G5");
            assertThat(service.listar(null, 1, 20).itens()).containsExactly(v);
            assertThat(service.listar(dono.getId(), 1, 20).itens()).containsExactly(v);

            service.remover(v.getId());
            verify(veiculos).delete(v);
        }

        @Test
        void validaPlacaDuplicadaClienteEVinculos() {
            VeiculoService service = service();
            when(veiculos.existsByPlacaValor("ABC1234")).thenReturn(true);
            VeiculoCommand placaDuplicada = new VeiculoCommand("ABC1234", "VW", "Gol", 2010, dono.getId());
            assertThatThrownBy(() -> service.criar(placaDuplicada))
                    .isInstanceOf(DomainException.class);
            VeiculoCommand clienteInexistente = new VeiculoCommand("XYZ9876", "VW", "Gol", 2010, UUID.randomUUID());
            assertThatThrownBy(() -> service.criar(clienteInexistente))
                    .isInstanceOf(RecursoNaoEncontradoException.class);

            Veiculo v = new Veiculo(Placa.of("XYZ9876"), "VW", "Gol", 2010, dono.getId());
            when(veiculos.findById(v.getId())).thenReturn(Optional.of(v));
            when(ordens.existsByVeiculoId(v.getId())).thenReturn(true);
            UUID idVeiculo = v.getId();
            assertThatThrownBy(() -> service.remover(idVeiculo)).isInstanceOf(DomainException.class);
        }
    }

    @Nested
    class Servicos {

        @Test
        void crud() {
            when(servicos.save(any())).thenAnswer(i -> i.getArgument(0));
            ServicoService service = new ServicoService(servicos);
            Servico s = service.criar(new ServicoCommand("Alinhamento", null, BigDecimal.TEN, 30, null));
            assertThat(s.isAtivo()).isTrue();
            when(servicos.findById(s.getId())).thenReturn(Optional.of(s));
            when(servicos.listar(1, 20)).thenReturn(pagina(s));

            assertThat(service.atualizar(s.getId(), new ServicoCommand("Alinhamento 3D", null, BigDecimal.TEN, 40, false)).isAtivo())
                    .isFalse();
            assertThat(service.atualizar(s.getId(), new ServicoCommand("Alinhamento 3D", null, BigDecimal.TEN, 40, true)).isAtivo())
                    .isTrue();
            assertThat(service.listar(1, 20).itens()).containsExactly(s);
            service.remover(s.getId());
            verify(servicos).delete(s);

            UUID inexistente = UUID.randomUUID();
            assertThatThrownBy(() -> service.buscar(inexistente)).isInstanceOf(RecursoNaoEncontradoException.class);
        }
    }

    @Nested
    class Pecas {

        PecaService service() {
            when(pecas.save(any())).thenAnswer(i -> i.getArgument(0));
            return new PecaService(pecas, movimentacoes, ordens);
        }

        @Test
        void criaComSaldoInicialERegistraEntradas() {
            PecaService service = service();
            Peca p = service.criar(new PecaCommand("filtro", "Filtro", null, TipoItemEstoque.PECA, BigDecimal.TEN, 5, 8));
            when(pecas.findById(p.getId())).thenReturn(Optional.of(p));

            service.registrarEntrada(p.getId(), 3, "Compra");

            assertThat(p.getQuantidadeEstoque()).isEqualTo(8);
            ArgumentCaptor<MovimentacaoEstoque> captor = ArgumentCaptor.forClass(MovimentacaoEstoque.class);
            verify(movimentacoes, times(2)).save(captor.capture());
            assertThat(captor.getAllValues()).extracting(MovimentacaoEstoque::tipo)
                    .containsExactly(MovimentacaoEstoque.Tipo.ENTRADA, MovimentacaoEstoque.Tipo.ENTRADA);

            when(pecas.listar(1, 20)).thenReturn(pagina(p));
            when(pecas.listarAbaixoDoMinimo(1, 20)).thenReturn(Pagina.vazia(1, 20));
            assertThat(service.listar(false, 1, 20).itens()).containsExactly(p);
            assertThat(service.listar(true, 1, 20).itens()).isEmpty();
            assertThat(service.buscar(p.getId())).isSameAs(p);
            service.movimentacoes(p.getId(), 2, 10);
            verify(movimentacoes).listarPorPeca(p.getId(), 2, 10);

            service.atualizar(p.getId(), new PecaCommand("x", "Filtro novo", null, TipoItemEstoque.PECA, BigDecimal.ONE, 0, 1));
            assertThat(p.getNome()).isEqualTo("Filtro novo");
            service.remover(p.getId());
            verify(pecas).delete(p);
        }

        @Test
        void semSaldoInicialNaoRegistraMovimentacaoECodigoUnico() {
            PecaService service = service();
            service.criar(new PecaCommand("novo", "Item", null, TipoItemEstoque.INSUMO, BigDecimal.ONE, 0, 0));
            verify(movimentacoes, never()).save(any());

            when(pecas.existsByCodigo("DUP")).thenReturn(true);
            PecaCommand codigoDuplicado = new PecaCommand("dup", "Item", null, TipoItemEstoque.INSUMO, BigDecimal.ONE, 0, 0);
            assertThatThrownBy(() -> service.criar(codigoDuplicado))
                    .isInstanceOf(DomainException.class);
        }

        @Test
        void naoRemovePecaDeOsEmAndamento() {
            PecaService service = service();
            Peca peca = service.criar(new PecaCommand("uso", "Em uso", null, TipoItemEstoque.PECA, BigDecimal.ONE, 1, 0));
            UUID idPeca = peca.getId();
            when(pecas.findById(idPeca)).thenReturn(Optional.of(peca));
            when(ordens.existsEmAndamentoComPeca(idPeca)).thenReturn(true);
            assertThatThrownBy(() -> service.remover(idPeca))
                    .isInstanceOf(DomainException.class).hasMessageContaining("em andamento");
            verify(pecas, never()).delete(any());
        }

        @Test
        void pecaInexistente() {
            PecaService service = service();
            UUID inexistente = UUID.randomUUID();
            assertThatThrownBy(() -> service.buscar(inexistente)).isInstanceOf(RecursoNaoEncontradoException.class);
        }
    }
}
