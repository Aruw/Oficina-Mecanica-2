package com.aruw.oficina.application.catalogo;

import com.aruw.oficina.application.catalogo.port.in.GerenciarServicosUseCase;
import com.aruw.oficina.application.catalogo.port.out.ServicoRepository;
import com.aruw.oficina.application.shared.CasoDeUso;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.application.shared.SomenteLeitura;
import com.aruw.oficina.domain.catalogo.Servico;

import java.util.UUID;

@CasoDeUso
public class ServicoService implements GerenciarServicosUseCase {

    private final ServicoRepository servicos;

    public ServicoService(ServicoRepository servicos) {
        this.servicos = servicos;
    }

    @Override
    public Servico criar(ServicoCommand comando) {
        Servico servico = new Servico(comando.nome(), comando.descricao(), comando.preco(), comando.tempoEstimadoMinutos());
        aplicarAtivo(servico, comando.ativo());
        return servicos.save(servico);
    }

    @Override
    public Servico atualizar(UUID id, ServicoCommand comando) {
        Servico servico = servicos.obter(id);
        servico.atualizar(comando.nome(), comando.descricao(), comando.preco(), comando.tempoEstimadoMinutos());
        aplicarAtivo(servico, comando.ativo());
        return servicos.save(servico);
    }

    private static void aplicarAtivo(Servico servico, Boolean ativo) {
        if (Boolean.FALSE.equals(ativo)) {
            servico.desativar();
        } else if (Boolean.TRUE.equals(ativo)) {
            servico.ativar();
        }
    }

    @Override
    @SomenteLeitura
    public Servico buscar(UUID id) {
        return servicos.obter(id);
    }

    @Override
    @SomenteLeitura
    public Pagina<Servico> listar(int pagina, int tamanho) {
        return servicos.listar(pagina, tamanho);
    }

    @Override
    public void remover(UUID id) {
        servicos.delete(servicos.obter(id));
    }
}
