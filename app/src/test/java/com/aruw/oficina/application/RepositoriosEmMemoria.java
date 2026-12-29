package com.aruw.oficina.application;

import com.aruw.oficina.application.catalogo.port.out.ServicoRepository;
import com.aruw.oficina.application.cliente.port.out.ClienteRepository;
import com.aruw.oficina.application.estoque.port.out.MovimentacaoEstoqueRepository;
import com.aruw.oficina.application.estoque.port.out.PecaRepository;
import com.aruw.oficina.application.ordemservico.port.out.OrdemServicoRepository;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.shared.port.out.PublicadorEventos;
import com.aruw.oficina.application.veiculo.port.out.VeiculoRepository;
import com.aruw.oficina.domain.catalogo.Servico;
import com.aruw.oficina.domain.cliente.Cliente;
import com.aruw.oficina.domain.estoque.MovimentacaoEstoque;
import com.aruw.oficina.domain.estoque.Peca;
import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import com.aruw.oficina.domain.shared.DomainEvent;
import com.aruw.oficina.domain.veiculo.Veiculo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

public class RepositoriosEmMemoria {

    public final Clientes clientes = new Clientes();
    public final Veiculos veiculos = new Veiculos();
    public final Servicos servicos = new Servicos();
    public final Pecas pecas = new Pecas();
    public final Movimentacoes movimentacoes = new Movimentacoes();
    public final Ordens ordens = new Ordens();
    public final List<DomainEvent> eventosPublicados = new ArrayList<>();
    public final PublicadorEventos publicador = agregado -> eventosPublicados.addAll(agregado.puxarEventos());

    abstract static class EmMemoria<T> {
        final Map<UUID, T> dados = new LinkedHashMap<>();
        private final Function<T, UUID> id;

        EmMemoria(Function<T, UUID> id) {
            this.id = id;
        }

        public T save(T item) {
            dados.put(id.apply(item), item);
            return item;
        }

        public Optional<T> findById(UUID chave) {
            return Optional.ofNullable(dados.get(chave));
        }

        public List<T> findAll() {
            return List.copyOf(dados.values());
        }

        public void delete(T item) {
            dados.remove(id.apply(item));
        }

        List<T> filtrar(Predicate<T> criterio) {
            return dados.values().stream().filter(criterio).toList();
        }
    }

    public static class Clientes extends EmMemoria<Cliente> implements ClienteRepository {
        Clientes() {
            super(Cliente::getId);
        }

        @Override
        public Optional<Cliente> findByDocumentoValor(String documento) {
            return filtrar(c -> c.getDocumento().getValor().equals(documento)).stream().findFirst();
        }

        @Override
        public boolean existsByDocumentoValor(String documento) {
            return findByDocumentoValor(documento).isPresent();
        }
    }

    public static class Veiculos extends EmMemoria<Veiculo> implements VeiculoRepository {
        Veiculos() {
            super(Veiculo::getId);
        }

        @Override
        public Optional<Veiculo> findByPlacaValor(String placa) {
            return filtrar(v -> v.getPlaca().getValor().equals(placa)).stream().findFirst();
        }

        @Override
        public boolean existsByPlacaValor(String placa) {
            return findByPlacaValor(placa).isPresent();
        }

        @Override
        public boolean existsByClienteId(UUID clienteId) {
            return !findByClienteId(clienteId).isEmpty();
        }

        @Override
        public List<Veiculo> findByClienteId(UUID clienteId) {
            return filtrar(v -> v.pertenceA(clienteId));
        }
    }

    public static class Servicos extends EmMemoria<Servico> implements ServicoRepository {
        Servicos() {
            super(Servico::getId);
        }
    }

    public static class Pecas extends EmMemoria<Peca> implements PecaRepository {
        Pecas() {
            super(Peca::getId);
        }

        @Override
        public boolean existsByCodigo(String codigo) {
            return !filtrar(p -> p.getCodigo().equals(codigo)).isEmpty();
        }
    }

    public static class Movimentacoes extends EmMemoria<MovimentacaoEstoque> implements MovimentacaoEstoqueRepository {
        Movimentacoes() {
            super(MovimentacaoEstoque::id);
        }

        @Override
        public List<MovimentacaoEstoque> findByPecaIdOrderByDataHoraDesc(UUID pecaId) {
            return filtrar(m -> m.pecaId().equals(pecaId)).stream()
                    .sorted(Comparator.comparing(MovimentacaoEstoque::dataHora).reversed())
                    .toList();
        }
    }

    public static class Ordens extends EmMemoria<OrdemServico> implements OrdemServicoRepository {
        Ordens() {
            super(OrdemServico::getId);
        }

        @Override
        public Pagina<OrdemServico> listarPorOrdemDeAtendimento(Collection<StatusOrdemServico> status, int pagina,
                                                                int tamanho) {
            List<OrdemServico> fila = filtrar(os -> status.contains(os.getStatus()));
            List<OrdemServico> itens = fila.stream()
                    .sorted(OrdemServico.ORDEM_DE_ATENDIMENTO)
                    .skip((long) (pagina - 1) * tamanho)
                    .limit(tamanho)
                    .toList();
            return new Pagina<>(itens, pagina, tamanho, fila.size());
        }

        @Override
        public boolean existsByClienteId(UUID clienteId) {
            return !filtrar(os -> os.pertenceAoCliente(clienteId)).isEmpty();
        }

        @Override
        public boolean existsByVeiculoId(UUID veiculoId) {
            return !filtrar(os -> os.getVeiculoId().equals(veiculoId)).isEmpty();
        }

        @Override
        public List<OrdemServico> findExecutadas() {
            return filtrar(os -> os.tempoExecucao().isPresent());
        }
    }
}
