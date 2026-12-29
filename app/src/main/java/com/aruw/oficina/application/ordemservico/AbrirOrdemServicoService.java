package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.cliente.port.out.ClienteRepository;
import com.aruw.oficina.application.ordemservico.port.in.AbrirOrdemServicoUseCase;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.application.veiculo.port.out.VeiculoRepository;
import com.aruw.oficina.domain.cliente.Cliente;
import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.shared.Documento;
import com.aruw.oficina.domain.shared.DomainException;
import com.aruw.oficina.domain.shared.Placa;
import com.aruw.oficina.domain.veiculo.Veiculo;

@CasoDeUso
public class AbrirOrdemServicoService implements AbrirOrdemServicoUseCase {

    private final ClienteRepository clientes;
    private final VeiculoRepository veiculos;
    private final InclusaoItens inclusaoItens;
    private final OrdensDeServico ordens;

    public AbrirOrdemServicoService(ClienteRepository clientes, VeiculoRepository veiculos, InclusaoItens inclusaoItens,
                                    OrdensDeServico ordens) {
        this.clientes = clientes;
        this.veiculos = veiculos;
        this.inclusaoItens = inclusaoItens;
        this.ordens = ordens;
    }

    @Override
    public OrdemServicoDetalhe abrir(AbrirOrdemServicoCommand comando) {
        if (comando.cliente() == null || comando.veiculo() == null) {
            throw new DomainException("Informe os dados do cliente e do veículo");
        }
        Cliente cliente = identificarOuCadastrarCliente(comando.cliente());
        Veiculo veiculo = identificarOuCadastrarVeiculo(comando.veiculo(), cliente);

        OrdemServico os = OrdemServico.abrir(cliente.getId(), veiculo.getId(), comando.descricaoProblema());
        comando.servicosOuVazio().forEach(s -> inclusaoItens.incluirServico(os, s.servicoId(), s.quantidade()));
        comando.pecasOuVazio().forEach(p -> inclusaoItens.incluirPeca(os, p.pecaId(), p.quantidade()));

        return OrdemServicoDetalhe.de(ordens.salvar(os), cliente, veiculo);
    }

    private Cliente identificarOuCadastrarCliente(AbrirOrdemServicoCommand.Cliente dados) {
        Documento documento = Documento.of(dados.documento());
        return clientes.findByDocumentoValor(documento.getValor()).orElseGet(() -> {
            if (dados.nome() == null || dados.nome().isBlank()) {
                throw new RecursoNaoEncontradoException(
                        "Cliente " + documento.formatado() + " não cadastrado: informe o nome para cadastrá-lo");
            }
            return clientes.save(new Cliente(dados.nome(), documento, dados.email(), dados.telefone()));
        });
    }

    private Veiculo identificarOuCadastrarVeiculo(AbrirOrdemServicoCommand.Veiculo dados, Cliente cliente) {
        Placa placa = Placa.of(dados.placa());
        Veiculo veiculo = veiculos.findByPlacaValor(placa.getValor()).orElseGet(() -> {
            if (dados.ano() == null) {
                throw new DomainException("Veículo " + placa + " não cadastrado: informe marca, modelo e ano");
            }
            return veiculos.save(new Veiculo(placa, dados.marca(), dados.modelo(), dados.ano(), cliente.getId()));
        });
        if (!veiculo.pertenceA(cliente.getId())) {
            throw new DomainException("O veículo " + placa + " está vinculado a outro cliente");
        }
        return veiculo;
    }
}
