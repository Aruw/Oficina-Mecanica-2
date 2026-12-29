package com.aruw.oficina.application.ordemservico;

import com.aruw.oficina.application.cliente.port.out.ClienteRepository;
import com.aruw.oficina.application.ordemservico.port.out.OrdemServicoRepository;
import com.aruw.oficina.application.shared.ComponenteDeAplicacao;
import com.aruw.oficina.application.shared.RecursoNaoEncontradoException;
import com.aruw.oficina.application.shared.port.out.PublicadorEventos;
import com.aruw.oficina.domain.ordemservico.OrdemServico;
import com.aruw.oficina.domain.shared.Documento;

import java.util.UUID;

@ComponenteDeAplicacao
public class OrdensDeServico {

    private final OrdemServicoRepository repositorio;
    private final ClienteRepository clientes;
    private final PublicadorEventos eventos;

    public OrdensDeServico(OrdemServicoRepository repositorio, ClienteRepository clientes, PublicadorEventos eventos) {
        this.repositorio = repositorio;
        this.clientes = clientes;
        this.eventos = eventos;
    }

    public OrdemServico obter(UUID id) {
        return repositorio.obter(id);
    }

    public OrdemServico obterDoTitular(UUID id, String documento) {
        String valor = Documento.of(documento).getValor();
        OrdemServico os = repositorio.obter(id);
        boolean doTitular = clientes.findById(os.getClienteId())
                .map(c -> c.getDocumento().getValor().equals(valor))
                .orElse(false);
        if (!doTitular) {
            throw new RecursoNaoEncontradoException("Ordem de serviço", id);
        }
        return os;
    }

    public OrdemServico salvar(OrdemServico os) {
        OrdemServico salva = repositorio.save(os);
        eventos.publicar(os);
        return salva;
    }
}
