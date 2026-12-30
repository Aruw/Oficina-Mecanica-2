package com.aruw.oficina.adapter.in.web.cliente;

import com.aruw.oficina.adapter.in.web.RespostaPaginada;
import com.aruw.oficina.adapter.in.web.validation.CpfOuCnpj;
import com.aruw.oficina.application.cliente.ClienteCommand;
import com.aruw.oficina.application.cliente.port.in.GerenciarClientesUseCase;
import com.aruw.oficina.domain.cliente.Cliente;
import com.aruw.oficina.domain.shared.Documento;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@Validated
@RequestMapping("/api/admin/clientes")
@Tag(name = "Clientes", description = "CRUD de clientes (identificados por CPF/CNPJ)")
@SecurityRequirement(name = "bearerAuth")
public class ClienteController {

    private final GerenciarClientesUseCase clientes;

    public ClienteController(GerenciarClientesUseCase clientes) {
        this.clientes = clientes;
    }

    public record ClienteRequest(
            @NotBlank @Size(max = 150) String nome,
            @NotBlank @CpfOuCnpj String documento,
            @Email @Size(max = 150) String email,
            @Size(max = 20) String telefone) {

        ClienteCommand toCommand() {
            return new ClienteCommand(nome, documento, email, telefone);
        }
    }

    public record ClienteResponse(UUID id, String nome, String documento, Documento.Tipo tipoDocumento, String email,
                                  String telefone, Instant criadoEm) {
        static ClienteResponse de(Cliente c) {
            return new ClienteResponse(c.getId(), c.getNome(), c.getDocumento().formatado(), c.getDocumento().getTipo(),
                    c.getEmail(), c.getTelefone(), c.getCriadoEm());
        }
    }

    @PostMapping
    @Operation(summary = "Cadastra cliente")
    public ResponseEntity<ClienteResponse> criar(@Valid @RequestBody ClienteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ClienteResponse.de(clientes.criar(request.toCommand())));
    }

    @GetMapping
    @Operation(summary = "Lista clientes por nome ou busca por documento (CPF/CNPJ)",
            description = "Paginada. Os totais vêm nos cabeçalhos X-Total-Count e X-Total-Pages.")
    public ResponseEntity<List<ClienteResponse>> listar(
            @RequestParam(required = false) String documento,
            @Parameter(description = "Número da página, a partir de 1")
            @RequestParam(defaultValue = "1") @Min(1) @Max(1_000_000) int pagina,
            @Parameter(description = "Itens por página, até 100")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int tamanho) {
        if (documento != null && !documento.isBlank()) {
            return ResponseEntity.ok(List.of(ClienteResponse.de(clientes.buscarPorDocumento(documento))));
        }
        return RespostaPaginada.de(clientes.listar(pagina, tamanho), ClienteResponse::de);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalha cliente")
    public ClienteResponse buscar(@PathVariable UUID id) {
        return ClienteResponse.de(clientes.buscar(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza nome e contatos do cliente (o documento é imutável)")
    public ClienteResponse atualizar(@PathVariable UUID id, @Valid @RequestBody ClienteRequest request) {
        return ClienteResponse.de(clientes.atualizar(id, request.toCommand()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove cliente sem veículos/OS vinculados (perfil ADMIN)")
    public ResponseEntity<Void> remover(@PathVariable UUID id) {
        clientes.remover(id);
        return ResponseEntity.noContent().build();
    }
}
