package com.aruw.oficina.application.catalogo.port.in;

import com.aruw.oficina.application.catalogo.ServicoCommand;
import com.aruw.oficina.domain.catalogo.Servico;

import java.util.List;
import java.util.UUID;

public interface GerenciarServicosUseCase {

    Servico criar(ServicoCommand comando);

    Servico atualizar(UUID id, ServicoCommand comando);

    Servico buscar(UUID id);

    List<Servico> listar();

    void remover(UUID id);
}
