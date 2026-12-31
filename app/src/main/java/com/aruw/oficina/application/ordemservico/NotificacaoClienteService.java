package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.cliente.port.out.ClienteRepository;
import com.aruw.oficina.application.ordemservico.port.in.NotificarClienteUseCase;
import com.aruw.oficina.application.ordemservico.port.out.NotificadorCliente;
import com.aruw.oficina.application.ordemservico.port.out.OrdemServicoRepository;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.application.shared.SomenteLeitura;
import com.aruw.oficina.application.veiculo.port.out.VeiculoRepository;
import com.aruw.oficina.domain.cliente.Cliente;
import com.aruw.oficina.domain.ordemservico.Orcamento;
import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.ordemservico.StatusOrdemServico;
import com.aruw.oficina.domain.veiculo.Veiculo;

import java.math.BigDecimal;
import java.util.UUID;

@CasoDeUso
public class NotificacaoClienteService implements NotificarClienteUseCase {

    private final OrdemServicoRepository ordens;
    private final ClienteRepository clientes;
    private final VeiculoRepository veiculos;
    private final NotificadorCliente notificador;

    public NotificacaoClienteService(OrdemServicoRepository ordens, ClienteRepository clientes,
                                     VeiculoRepository veiculos, NotificadorCliente notificador) {
        this.ordens = ordens;
        this.clientes = clientes;
        this.veiculos = veiculos;
        this.notificador = notificador;
    }

    @Override
    @SomenteLeitura
    public void notificarStatus(UUID osId, StatusOrdemServico status) {
        OrdemServico os = ordens.obter(osId);
        Cliente cliente = clientes.obter(os.getClienteId());
        if (!cliente.possuiEmail()) {
            return;
        }
        String placa = veiculos.findById(os.getVeiculoId()).map(Veiculo::getPlaca).map(Object::toString).orElse(null);
        notificador.notificar(new NotificacaoStatus(os.getId(), cliente.getNome(), cliente.getEmail(), placa,
                status, valorAguardandoAprovacao(os, status)));
    }

    private static BigDecimal valorAguardandoAprovacao(OrdemServico os, StatusOrdemServico status) {
        if (status != StatusOrdemServico.AGUARDANDO_APROVACAO) {
            return null;
        }
        return os.getOrcamento().map(Orcamento::valorTotal).orElse(null);
    }
}
