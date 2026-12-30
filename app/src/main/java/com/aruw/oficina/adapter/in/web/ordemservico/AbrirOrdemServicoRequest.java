package com.aruw.oficina.adapter.in.web.ordemservico;

import com.aruw.oficina.adapter.in.web.validation.CpfOuCnpj;
import com.aruw.oficina.adapter.in.web.validation.PlacaValida;
import com.aruw.oficina.application.ordemservico.AbrirOrdemServicoCommand;
import com.aruw.oficina.domain.ordemservico.ItemServico;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record AbrirOrdemServicoRequest(
        @NotNull @Valid ClienteOs cliente,
        @NotNull @Valid VeiculoOs veiculo,
        @Size(max = 1000) String descricaoProblema,
        List<@NotNull @Valid ItemServicoRequest> servicos,
        List<@NotNull @Valid ItemPecaRequest> pecas) {

    public record ClienteOs(
            @NotBlank @CpfOuCnpj String documento,
            @Size(max = 150) String nome,
            @Email @Size(max = 150) String email,
            @Size(max = 20) String telefone) {
    }

    public record VeiculoOs(
            @NotBlank @PlacaValida String placa,
            @Size(max = 60) String marca,
            @Size(max = 80) String modelo,
            @Min(1900) @Max(2100) Integer ano) {
    }

    public record ItemServicoRequest(@NotNull UUID servicoId,
                                     @Min(1) @Max(ItemServico.QUANTIDADE_MAXIMA) Integer quantidade) {
        int quantidadeOuUm() {
            return quantidade == null ? 1 : quantidade;
        }
    }

    public record ItemPecaRequest(@NotNull UUID pecaId, @NotNull @Min(1) Integer quantidade) {
    }

    AbrirOrdemServicoCommand toCommand() {
        return new AbrirOrdemServicoCommand(
                new AbrirOrdemServicoCommand.Cliente(cliente.documento(), cliente.nome(), cliente.email(), cliente.telefone()),
                new AbrirOrdemServicoCommand.Veiculo(veiculo.placa(), veiculo.marca(), veiculo.modelo(), veiculo.ano()),
                descricaoProblema,
                servicos == null ? List.of() : servicos.stream()
                        .map(s -> new AbrirOrdemServicoCommand.ItemServico(s.servicoId(), s.quantidadeOuUm())).toList(),
                pecas == null ? List.of() : pecas.stream()
                        .map(p -> new AbrirOrdemServicoCommand.ItemPeca(p.pecaId(), p.quantidade())).toList());
    }
}
