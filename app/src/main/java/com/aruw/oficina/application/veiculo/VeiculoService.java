package com.aruw.oficina.application.veiculo;

import com.aruw.oficina.application.cliente.port.out.ClienteRepository;
import com.aruw.oficina.application.ordemservico.port.out.OrdemServicoRepository;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.application.shared.SomenteLeitura;
import com.aruw.oficina.application.veiculo.port.in.GerenciarVeiculosUseCase;
import com.aruw.oficina.application.veiculo.port.out.VeiculoRepository;
import com.aruw.oficina.domain.shared.DomainException;
import com.aruw.oficina.domain.shared.Placa;
import com.aruw.oficina.domain.veiculo.Veiculo;

import java.util.UUID;

@CasoDeUso
public class VeiculoService implements GerenciarVeiculosUseCase {

    private final VeiculoRepository veiculos;
    private final ClienteRepository clientes;
    private final OrdemServicoRepository ordens;

    public VeiculoService(VeiculoRepository veiculos, ClienteRepository clientes, OrdemServicoRepository ordens) {
        this.veiculos = veiculos;
        this.clientes = clientes;
        this.ordens = ordens;
    }

    @Override
    public Veiculo criar(VeiculoCommand comando) {
        Placa placa = Placa.of(comando.placa());
        if (veiculos.existsByPlacaValor(placa.getValor())) {
            throw new DomainException("Já existe veículo cadastrado com a placa " + placa);
        }
        exigirCliente(comando.clienteId());
        return veiculos.save(new Veiculo(placa, comando.marca(), comando.modelo(), comando.ano(), comando.clienteId()));
    }

    @Override
    public Veiculo atualizar(UUID id, VeiculoCommand comando) {
        Veiculo veiculo = veiculos.obter(id);
        exigirCliente(comando.clienteId());
        veiculo.atualizar(comando.marca(), comando.modelo(), comando.ano(), comando.clienteId());
        return veiculos.save(veiculo);
    }

    @Override
    @SomenteLeitura
    public Veiculo buscar(UUID id) {
        return veiculos.obter(id);
    }

    @Override
    @SomenteLeitura
    public Pagina<Veiculo> listar(UUID clienteId, int pagina, int tamanho) {
        return clienteId == null
                ? veiculos.listar(pagina, tamanho)
                : veiculos.listarPorCliente(clienteId, pagina, tamanho);
    }

    @Override
    public void remover(UUID id) {
        Veiculo veiculo = veiculos.obter(id);
        if (ordens.existsByVeiculoId(id)) {
            throw new DomainException("Veículo possui ordens de serviço vinculadas e não pode ser removido");
        }
        veiculos.delete(veiculo);
    }

    private void exigirCliente(UUID clienteId) {
        if (clienteId == null || clientes.findById(clienteId).isEmpty()) {
            throw new RecursoNaoEncontradoException("Cliente", clienteId);
        }
    }
}
