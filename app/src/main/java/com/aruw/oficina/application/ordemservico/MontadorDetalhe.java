package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.cliente.port.out.ClienteRepository;
import com.aruw.oficina.application.shared.ComponenteDeAplicacao;
import com.aruw.oficina.application.veiculo.port.out.VeiculoRepository;
import com.aruw.oficina.domain.cliente.Cliente;
import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.veiculo.Veiculo;

@ComponenteDeAplicacao
public class MontadorDetalhe {

    private final ClienteRepository clientes;
    private final VeiculoRepository veiculos;

    public MontadorDetalhe(ClienteRepository clientes, VeiculoRepository veiculos) {
        this.clientes = clientes;
        this.veiculos = veiculos;
    }

    public OrdemServicoDetalhe detalhar(OrdemServico os) {
        Cliente cliente = clientes.findById(os.getClienteId()).orElse(null);
        Veiculo veiculo = veiculos.findById(os.getVeiculoId()).orElse(null);
        return OrdemServicoDetalhe.de(os, cliente, veiculo);
    }
}
