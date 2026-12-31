package com.aruw.oficina.application.catalogo.port.in;

import com.aruw.oficina.application.catalogo.ServicoCommand;
import com.aruw.oficina.application.shared.Pagina;
import com.aruw.oficina.domain.catalogo.Servico;

import java.util.UUID;

public interface GerenciarServicosUseCase {

    Servico criar(ServicoCommand comando);

    Servico atualizar(UUID id, ServicoCommand comando);

    Servico buscar(UUID id);

    Pagina<Servico> listar(int pagina, int tamanho);

    void remover(UUID id);
}
