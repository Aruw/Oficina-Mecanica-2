package com.aruw.oficina.application.cliente;

import com.aruw.oficina.application.cliente.port.in.GerenciarClientesUseCase;
import com.aruw.oficina.application.cliente.port.out.ClienteRepository;
import com.aruw.oficina.application.ordemservico.port.out.OrdemServicoRepository;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.application.shared.SomenteLeitura;
import com.aruw.oficina.application.veiculo.port.out.VeiculoRepository;
import com.aruw.oficina.domain.cliente.Cliente;
import com.aruw.oficina.domain.shared.Documento;
import com.aruw.oficina.domain.shared.DomainException;

import java.util.UUID;

@CasoDeUso
public class ClienteService implements GerenciarClientesUseCase {

    private final ClienteRepository clientes;
    private final VeiculoRepository veiculos;
    private final OrdemServicoRepository ordens;

    public ClienteService(ClienteRepository clientes, VeiculoRepository veiculos, OrdemServicoRepository ordens) {
        this.clientes = clientes;
        this.veiculos = veiculos;
        this.ordens = ordens;
    }

    @Override
    public Cliente criar(ClienteCommand comando) {
        Documento documento = Documento.of(comando.documento());
        if (clientes.existsByDocumentoValor(documento.getValor())) {
            throw new DomainException("Já existe cliente cadastrado com o documento " + documento.formatado());
        }
        return clientes.save(new Cliente(comando.nome(), documento, comando.email(), comando.telefone()));
    }

    @Override
    public Cliente atualizar(UUID id, ClienteCommand comando) {
        Cliente cliente = clientes.obter(id);
        cliente.atualizar(comando.nome(), comando.email(), comando.telefone());
        return clientes.save(cliente);
    }

    @Override
    @SomenteLeitura
    public Cliente buscar(UUID id) {
        return clientes.obter(id);
    }

    @Override
    @SomenteLeitura
    public Cliente buscarPorDocumento(String documento) {
        String valor = Documento.of(documento).getValor();
        return clientes.findByDocumentoValor(valor)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Cliente", documento));
    }

    @Override
    @SomenteLeitura
    public Pagina<Cliente> listar(int pagina, int tamanho) {
        return clientes.listar(pagina, tamanho);
    }

    @Override
    public void remover(UUID id) {
        Cliente cliente = clientes.obter(id);
        if (veiculos.existsByClienteId(id) || ordens.existsByClienteId(id)) {
            throw new DomainException("Cliente possui veículos ou ordens de serviço vinculados e não pode ser removido");
        }
        clientes.delete(cliente);
    }
}
