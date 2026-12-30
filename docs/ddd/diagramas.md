# Diagramas DDD

Estado do modelo na **Fase 2**. Os PDFs desta pasta são o registro histórico da Fase 1.

## 1. Subdomínios e Bounded Contexts

| Bounded Context                       | Tipo de subdomínio | Responsabilidade                                                                                               | Pacotes                                                                          |
|---------------------------------------|--------------------|----------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------|
| **Ordem de Serviço**                  | Núcleo (*core*)    | Ciclo de vida da OS, orçamento, decisão por três canais, fila de atendimento, notificação ao cliente, métricas | `domain.ordemservico`, `application.ordemservico`                                |
| **Estoque**                           | Suporte            | Peças/insumos, saldo, movimentações, alerta de mínimo                                                          | `domain.estoque`, `application.estoque`                                          |
| **Catálogo de Serviços**              | Suporte            | Serviços oferecidos, preço e tempo estimado                                                                    | `domain.catalogo`, `application.catalogo`                                        |
| **Clientes e Veículos (Atendimento)** | Suporte            | Cadastro e identificação por CPF/CNPJ e placa                                                                  | `domain.cliente`, `domain.veiculo`, `application.cliente`, `application.veiculo` |
| **Identidade e Acesso**               | Genérico           | Usuários internos, autenticação JWT                                                                            | `infrastructure.security`                                                        |

> A aplicação é um monólito modular: os contextos convivem no mesmo deployable e banco, separados por pacotes.
> As fronteiras são respeitadas referenciando outros agregados **apenas por identidade (UUID)** e
> copiando os dados necessários (nome e preço congelados nos itens da OS).

## 2. Mapa de Contextos

```mermaid
flowchart TB
    subgraph CORE["🟥 Core — Ordem de Serviço"]
        OS[Ordem de Serviço<br/>Orçamento · Status · Fila · Métricas]
    end
    subgraph SUP1["Suporte — Estoque"]
        EST[Peça / Insumo<br/>Movimentações]
    end
    subgraph SUP2["Suporte — Catálogo"]
        CAT[Serviço]
    end
    subgraph SUP3["Suporte — Atendimento"]
        CLI[Cliente]
        VEI[Veículo]
    end
    subgraph GEN["Genérico — Identidade e Acesso"]
        IAM[Usuário · JWT]
    end
    APP([App do cliente]):::ext
    PAR([Sistema parceiro]):::ext
    MAIL([Servidor de e-mail]):::ext

    CAT -- "Customer/Supplier<br/>(OS consome nome e preço)" --> OS
    EST -- "Customer/Supplier<br/>(disponibilidade e baixa)" --> OS
    CLI -- "Conformist<br/>(identificação por CPF/CNPJ)" --> OS
    VEI -- "Conformist<br/>(identificação por placa)" --> OS
    OS -- "Open Host Service<br/>/api/public (Published Language: JSON)" --> APP
    PAR -- "Open Host Service<br/>/api/webhooks/orcamentos (JSON + HMAC)" --> OS
    OS -- "Aviso de status<br/>(porta NotificadorCliente)" --> MAIL
    IAM -. "protege /api/admin" .-> OS

    classDef ext fill:#eee,stroke:#777
```

## 3. Agregados, entidades e objetos de valor

```mermaid
classDiagram
    direction TB

    class OrdemServico {
        <<Aggregate Root>>
        UUID id
        UUID clienteId
        UUID veiculoId
        StatusOrdemServico status
        String descricaoProblema
        Instant criadaEm / execucaoIniciadaEm / finalizadaEm / entregueEm
        +abrir(clienteId, veiculoId, descricao)$
        +adicionarServico(...)
        +adicionarPeca(...)
        +iniciarDiagnostico()
        +gerarOrcamento() Orcamento
        +aprovarOrcamento(canal)
        +rejeitarOrcamento(motivo, canal)
        +orcamentoJaDecididoComo(situacao) boolean
        +finalizar()
        +entregar()
        +tempoExecucao() Duration
    }
    class ItemServico {
        <<Entity>>
        UUID id
        UUID servicoId
        String nome
        BigDecimal precoUnitario
        int quantidade
        +subtotal()
    }
    class ItemPeca {
        <<Entity>>
        UUID id
        UUID pecaId
        String nome
        TipoItemEstoque tipo
        BigDecimal precoUnitario
        int quantidade
        +subtotal()
    }
    class Orcamento {
        <<Value Object>>
        BigDecimal valorServicos
        BigDecimal valorPecas
        BigDecimal valorTotal
        SituacaoOrcamento situacao
        CanalDecisao canalDecisao
        +aprovar(canal) Orcamento
        +rejeitar(motivo, canal) Orcamento
    }
    class CanalDecisao {
        <<Enum>>
        OFICINA
        CLIENTE
        NOTIFICACAO_EXTERNA
    }
    class MudancaStatus {
        <<Value Object>>
        StatusOrdemServico status
        Instant dataHora
    }
    class StatusOrdemServico {
        <<Enum>>
        RECEBIDA
        EM_DIAGNOSTICO
        AGUARDANDO_APROVACAO
        EM_EXECUCAO
        FINALIZADA
        ENTREGUE
        +prioridade() int
        +emAndamento()$
        +proximosPermitidos()
    }

    class Cliente {
        <<Aggregate Root>>
        UUID id
        String nome
        String email
        String telefone
    }
    class Documento {
        <<Value Object>>
        String valor
        Tipo tipo (CPF|CNPJ)
        +of(String)$
    }
    class Veiculo {
        <<Aggregate Root>>
        UUID id
        String marca
        String modelo
        int ano
        UUID clienteId
    }
    class Placa {
        <<Value Object>>
        String valor
        +of(String)$
        +isMercosul()
    }
    class Servico {
        <<Aggregate Root>>
        UUID id
        String nome
        BigDecimal preco
        int tempoEstimadoMinutos
        boolean ativo
    }
    class Peca {
        <<Aggregate Root>>
        UUID id
        String codigo
        String nome
        TipoItemEstoque tipo
        BigDecimal precoUnitario
        int quantidadeEstoque
        int estoqueMinimo
        +darEntrada(qtd)
        +darBaixa(qtd)
    }
    class MovimentacaoEstoque {
        <<Record>>
        UUID pecaId
        Tipo tipo (ENTRADA|SAIDA)
        int quantidade
        UUID ordemServicoId
    }

    OrdemServico "1" *-- "0..*" ItemServico
    OrdemServico "1" *-- "0..*" ItemPeca
    OrdemServico "1" *-- "0..1" Orcamento
    OrdemServico "1" *-- "1..*" MudancaStatus
    OrdemServico --> StatusOrdemServico
    Orcamento --> CanalDecisao
    Cliente *-- Documento
    Veiculo *-- Placa
    OrdemServico ..> Cliente : clienteId
    OrdemServico ..> Veiculo : veiculoId
    Veiculo ..> Cliente : clienteId
    ItemServico ..> Servico : servicoId
    ItemPeca ..> Peca : pecaId
    MovimentacaoEstoque ..> Peca : pecaId
```

Linhas tracejadas = referência **por identidade** entre agregados (sem navegação de objeto).

As classes de domínio são Java puro. As entidades JPA ficam em `adapter.out.persistence.entity` e são convertidas de/para o
domínio pelos adaptadores, com `reconstituir(...)`.

## 4. Máquina de estados da OS

```mermaid
stateDiagram-v2
    [*] --> RECEBIDA : Abrir OS
    RECEBIDA --> EM_DIAGNOSTICO : Iniciar diagnóstico
    EM_DIAGNOSTICO --> AGUARDANDO_APROVACAO : Gerar orçamento (automático)
    AGUARDANDO_APROVACAO --> EM_EXECUCAO : Orçamento aprovado (automático + baixa de estoque)
    AGUARDANDO_APROVACAO --> FINALIZADA : Orçamento rejeitado (automático)
    EM_EXECUCAO --> FINALIZADA : Finalizar
    FINALIZADA --> ENTREGUE : Entregar veículo
    ENTREGUE --> [*]

    note right of RECEBIDA : Itens podem ser incluídos/removidos
    note right of EM_DIAGNOSTICO : Itens podem ser incluídos/removidos
```

Qualquer outra transição lança `TransicaoStatusInvalidaException` (HTTP 409).

A aprovação e a rejeição podem vir da oficina, do cliente ou de um sistema parceiro (webhook); a transição é a mesma, e o
canal fica registrado no orçamento. A abertura e cada mudança de status geram um aviso por e-mail ao cliente que tiver
e-mail cadastrado.

## 5. Sequência — aprovação do orçamento pelo cliente

```mermaid
sequenceDiagram
    autonumber
    actor C as Cliente (app)
    participant API as AcompanhamentoController
    participant UC as DecidirOrcamentoUseCase<br/>(DecisaoOrcamentoService)
    participant OS as OrdemServico (agregado)
    participant BE as BaixaEstoque / Peca
    participant DB as Portas de saída<br/>(PostgreSQL)
    participant N as NotificacaoStatusListener

    C->>API: POST /api/public/ordens-servico/{id}/orcamento/aprovacao {documento}
    API->>UC: aprovarPeloCliente(id, documento)
    Note over UC,DB: transação aplicada pela infraestrutura (@CasoDeUso) — tudo ou nada
    UC->>DB: busca a OS e confere CPF/CNPJ do titular
    UC->>OS: aprovarOrcamento(CLIENTE)
    OS-->>UC: status EM_EXECUCAO + eventos
    UC->>BE: baixarItensDa(os)
    loop cada ItemPeca
        BE->>BE: darBaixa (saldo ≥ quantidade, senão exceção e rollback)
        BE->>DB: salva MovimentacaoEstoque (SAÍDA) e Peca
    end
    UC->>DB: salva a OS e publica os eventos
    DB-->>UC: commit
    UC-->>API: OrdemServicoDetalhe
    API-->>C: 200 OK
    UC-)N: StatusOrdemServicoAlterado (após o commit, assíncrono)
    N->>N: NotificarClienteUseCase envia o e-mail
```

## 6. Sequência — decisão por notificação externa (webhook)

```mermaid
sequenceDiagram
    autonumber
    participant P as Sistema parceiro
    participant WH as WebhookOrcamentoController
    participant V as VerificadorAssinatura
    participant UC as DecidirOrcamentoUseCase
    participant OS as OrdemServico (agregado)

    P->>WH: POST /api/webhooks/orcamentos + X-Assinatura
    WH->>V: validar(corpo, assinatura)
    alt assinatura ausente ou inválida
        WH-->>P: 401
    else assinatura válida
        WH->>UC: registrarDecisaoExterna(comando)
        UC->>OS: orcamentoJaDecididoComo(decisão)
        alt mesma decisão já registrada
            WH-->>P: 200 jaProcessada = true (nada muda)
        else orçamento pendente
            UC->>OS: aprovarOrcamento ou rejeitarOrcamento (NOTIFICACAO_EXTERNA)
            Note over UC,OS: na aprovação, baixa o estoque na mesma transação
            WH-->>P: 200 jaProcessada = false
        else decisão diferente da registrada
            WH-->>P: 409 ORCAMENTO_JA_DECIDIDO
        end
    end
```

## 7. Arquitetura Hexagonal

As dependências apontam para dentro. Detalhes em [arquitetura.md](../arquitetura.md).

```mermaid
flowchart TB
    subgraph IN["adapter.in.web — entrada (REST, webhook, DTOs, validação, erros RFC 7807)"]
        CTRL["Controllers"]
    end
    subgraph APP["application — casos de uso, sem Spring"]
        PIN["Portas de entrada<br/>(port.in)"]
        UC["Casos de uso<br/>(@CasoDeUso)"]
        POUT["Portas de saída<br/>(port.out)"]
    end
    subgraph DOM["domain — Java puro"]
        MOD["Agregados, objetos de valor,<br/>eventos e regras"]
    end
    subgraph OUT["adapter.out — saída"]
        PER["persistence (JPA)"]
        NOT["notificacao (e-mail)"]
        EVT["evento (Spring)"]
    end
    INF["infrastructure<br/>beans, transações (AOP), segurança JWT, OpenAPI"]

    CTRL --> PIN --> UC --> MOD
    UC --> POUT
    PER & NOT & EVT -. implementam .-> POUT
    INF -. compõe .-> APP
```
