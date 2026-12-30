# Arquitetura — Fase 2

## Visão geral

**Monólito modular em Arquitetura Hexagonal (Ports & Adapters)**, seguindo a regra de dependência da Clean
Architecture e mantendo o modelo DDD da Fase 1. Um único *deployable* Spring Boot, *stateless*, executado em
Kubernetes com autoscaling horizontal e PostgreSQL como banco.

```
             ┌─────────────────────────── adapter.in.web ───────────────────────────┐
 Atendente ─►│ /api/admin/**   Cliente ─► /api/public/**   Parceiro ─► /api/webhooks/** │
             └───────────────────────────────┬──────────────────────────────────────┘
                                             │ chama apenas PORTAS DE ENTRADA (interfaces)
             ┌────────────────────────────── application ─────────────────────────────┐
             │ port.in  ◄── casos de uso (@CasoDeUso) ──► port.out (Repository,          │
             │                     │                       NotificadorCliente, Publicador)│
             └─────────────────────┼─────────────────────────────▲────────────────────┘
                                   ▼                             │ implementam
             ┌──────────── domain (Java puro) ────────────┐   ┌──┴───────────── adapter.out ─────────────┐
             │ OrdemServico · Orcamento · Status · Peca … │   │ persistence (JPA) · notificacao (SMTP) · │
             └────────────────────────────────────────────┘   │ evento (Spring events)                   │
                                                              └──────────────────────────────────────────┘
             infrastructure: registra os casos de uso como beans, aplica transações (AOP), segurança JWT, OpenAPI
```

## Camadas e regra de dependência

| Camada                 | Pacote                   | Conhece                                       | Não pode conhecer                            |
|------------------------|--------------------------|-----------------------------------------------|----------------------------------------------|
| Domínio                | `domain`                 | apenas Java                                   | Spring, JPA, Jackson, aplicação, adaptadores |
| Aplicação              | `application.<contexto>` | domínio                                       | Spring, JPA, adaptadores                     |
| Adaptadores de entrada | `adapter.in.web`         | portas de entrada, DTOs da aplicação, domínio | adaptadores de saída, repositórios           |
| Adaptadores de saída   | `adapter.out.*`          | portas de saída, domínio                      | adaptadores de entrada                       |
| Infraestrutura         | `infrastructure`         | tudo (é a "raiz de composição")               | —                                            |

Essas regras são **testes automatizados** ([ArquiteturaHexagonalTest](../app/src/test/java/com/aruw/oficina/arquitetura/ArquiteturaHexagonalTest.java),
ArchUnit): se alguém importar `org.springframework` no domínio, ou um controller usar um repositório, o build quebra.

## Organização dos pacotes

```
com.aruw.oficina
├── domain
│   ├── shared/        AggregateRoot, DomainEvent, DomainException, Documento, Placa
│   ├── cliente/  veiculo/  catalogo/
│   ├── estoque/       Peca, MovimentacaoEstoque (record), eventos
│   └── ordemservico/  OrdemServico, ItemServico/ItemPeca (records), Orcamento (record), MudancaStatus,
│                      StatusOrdemServico (prioridade e "em andamento"), CanalDecisao, eventos
├── application
│   ├── shared/        @CasoDeUso, @ComponenteDeAplicacao, @SomenteLeitura, port.out.PublicadorEventos
│   ├── cliente/ veiculo/ catalogo/ estoque/     port.in (use case), port.out (repository), *Service, *Command
│   └── ordemservico/
│       ├── port/in/   AbrirOrdemServico, ConsultarOrdemServico, GerenciarItens, ConduzirOrdemServico,
│       │              DecidirOrcamento, ConsultarMetricas, NotificarCliente
│       ├── port/out/  OrdemServicoRepository, MetricasRepository, NotificadorCliente
│       ├── *Service   uma implementação coesa por porta
│       ├── OrdensDeServico, InclusaoItens, MontadorDetalhe   (colaboradores compartilhados)
│       └── modelos de leitura: OrdemServicoDetalhe, OrdemServicoResumo, SituacaoOrdemServico
├── adapter
│   ├── in/web/        controllers, AbrirOrdemServicoRequest, webhook (VerificadorAssinatura HMAC), validação,
│   │                  ApiExceptionHandler (RFC 7807)
│   └── out/
│       ├── persistence/   entity/ (JPA), jpa/ (Spring Data), *PersistenceAdapter (mapeamento domínio ⇄ entidade)
│       ├── notificacao/   EmailNotificadorCliente, LogNotificadorCliente, listeners de eventos
│       └── evento/        SpringPublicadorEventos
└── infrastructure
    ├── config/        CasosDeUsoConfig (beans + transações), AsyncConfig, OpenApiConfig
    └── security/      SecurityConfig, JWT, Usuario, AutenticacaoService
```

## Refatoração (Fase 1 → Fase 2)

| Antes (Fase 1)                                                 | Depois (Fase 2)                                                                                         | Ganho                                                                 |
|----------------------------------------------------------------|---------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------|
| Entidades de domínio com `@Entity`, `@Column`, `@Embeddable`   | Domínio puro + entidades JPA no adaptador (`*Entity`) e conversão via `reconstituir(...)`               | Domínio independente de ORM; esquema pode mudar sem tocar regras      |
| Interfaces `*Repository` no domínio estendidas por Spring Data | Portas `port.out.*Repository` implementadas por `*PersistenceAdapter`                                   | Inversão de dependência explícita; testes com repositórios em memória |
| `@Service`/`@Transactional` nos serviços de aplicação          | `@CasoDeUso`/`@SomenteLeitura` (anotações próprias) + `TransactionInterceptor` aplicado por AOP         | Aplicação sem Spring; transação continua por caso de uso              |
| `OrdemServicoService` com ~20 responsabilidades                | 7 casos de uso + 3 colaboradores coesos                                                                 | SRP, leitura e testes mais simples                                    |
| Controllers dependiam das classes concretas                    | Controllers dependem de **portas de entrada**                                                           | Baixo acoplamento                                                     |
| Itens/orçamento/histórico como classes mutáveis                | `record`s imutáveis                                                                                     | Menos estados inválidos                                               |
| `NotificacaoListener` só registrava log                        | Evento → `NotificarClienteUseCase` → porta `NotificadorCliente` → e-mail SMTP (assíncrono, após commit) | Atualização de status por e-mail sem acoplar o domínio ao SMTP        |

## Transações

- Cada método público de uma classe `@CasoDeUso` roda em **uma transação**; métodos `@SomenteLeitura` usam transação
  somente leitura. A regra fica em [CasosDeUsoConfig](../app/src/main/java/com/aruw/oficina/infrastructure/config/CasosDeUsoConfig.java)
  (um `Advisor` com `TransactionInterceptor`).
- **Aprovação do orçamento** (oficina, cliente ou webhook): muda o status, baixa o estoque de cada peça e grava as
  movimentações na mesma transação — sem saldo, nada é gravado (HTTP 409).
- **Baixa de estoque simultânea:** a peça é bloqueada (`SELECT ... FOR UPDATE`) até o fim da transação, então aprovações
  de OS diferentes com a mesma peça esperam a vez em vez de falhar. As peças são bloqueadas sempre na mesma ordem.
- **Demais conflitos entre réplicas** (`@Version` ou cadastro duplicado): o caso de uso é repetido em uma transação nova,
  até 5 vezes ([RepeticaoEmConflito](../app/src/main/java/com/aruw/oficina/infrastructure/config/RepeticaoEmConflito.java)).
  Se o conflito persistir → HTTP 409.
- Eventos de domínio são publicados após o `save` e tratados com `@TransactionalEventListener` (após o *commit*);
  o envio de e-mail é `@Async`.

## Fluxos novos

### Fila de atendimento
`ConsultaOrdemServicoService.listarFilaDeAtendimento` busca apenas status **em andamento** (o banco filtra por
`status IN (...)`) e já devolve a página pedida em ordem: Em execução > Aguardando aprovação > Em diagnóstico > Recebida, e
as mais antigas primeiro. A prioridade vem do domínio (`StatusOrdemServico.prioridade()`), e o adaptador a usa para montar a
ordenação da consulta. A página (`pagina`, a partir de 1, e `tamanho`, de 1 a 100, padrão 20) traz os totais nos cabeçalhos
`X-Total-Count` e `X-Total-Pages`. Com 40 mil OS na fila, a resposta caiu de 3 a 5 s para cerca de 0,1 s. OS Finalizadas e Entregues
continuam no banco (exclusão **lógica** da listagem) e seguem consultáveis por id/status.

### Webhook de aprovação
`WebhookOrcamentoController` valida `X-Assinatura` (HMAC-SHA256 do corpo bruto, comparação em tempo constante) e
chama `DecidirOrcamentoUseCase.registrarDecisaoExterna`. Repetir a mesma decisão retorna `jaProcessada=true` sem efeitos
colaterais. Nos conflitos (409), o campo `codigo` diz o motivo: `ORCAMENTO_JA_DECIDIDO` (decisão divergente),
`ESTOQUE_INSUFICIENTE`, `STATUS_NAO_PERMITE` ou `ALTERACAO_CONCORRENTE` (o parceiro pode reenviar). O canal (`OFICINA`, `CLIENTE`, `NOTIFICACAO_EXTERNA`) fica registrado no orçamento.

### Notificação de status por e-mail
`OrdemServicoAberta`/`StatusOrdemServicoAlterado` → `NotificacaoStatusListener` (assíncrono) →
`NotificacaoClienteService` → `NotificadorCliente` (SMTP real com `NOTIFICACAO_EMAIL_HABILITADO=true`, senão log).
O aviso usa o status que veio no evento, e não o atual da OS: se ela avançar antes do envio, o cliente ainda recebe um
e-mail correto para cada mudança. No e-mail do orçamento, o cliente é orientado a responder à
oficina, que registra a decisão em `/api/admin/ordens-servico/{id}/orcamento`.

### Listagens e tempo médio
Clientes, veículos, serviços, peças e movimentações de estoque usam a mesma paginação da fila (`pagina`, `tamanho` e os
cabeçalhos de totais). O tempo médio de execução é calculado pelo banco (`MetricasRepository`), sem carregar as OS na memória.

## Segurança

- JWT HS256 nas rotas `/api/admin/**` (`DELETE` exige `ADMIN`); `/api/public/**` exige número da OS + CPF/CNPJ do titular.
- Webhook autenticado por HMAC com segredo compartilhado (`WEBHOOK_SECRET`, vindo de Secret do Kubernetes).
- Segredos fora do código: variáveis de ambiente → `Secret` no Kubernetes → GitHub Secrets no pipeline; senha do
  banco gerada pelo Terraform.
- Contêiner não-root, `readOnlyRootFilesystem`, `capabilities: drop ALL`, `seccompProfile: RuntimeDefault`.

## Observabilidade

O agente Java do OpenTelemetry coleta logs, métricas e traces e os envia ao pod `oficina-observabilidade`, que reúne o
coletor, Loki, Prometheus, Tempo e Grafana. O domínio e os casos de uso não conhecem nenhuma dessas ferramentas. Decisão e
limites no [ADR 0004](adr/0004-observabilidade-opentelemetry-grafana.md).

## Escalabilidade e resiliência

| Decisão | Motivo |
|---|---|
| API *stateless* (JWT, sem sessão) | Qualquer réplica atende qualquer requisição → escala horizontal |
| HPA por CPU (70%) **e** memória (80%), 2–6 réplicas, *scale-down* com janela de 2 min | Absorve picos sem "efeito sanfona"; mínimo de 2 garante disponibilidade |
| `requests`/`limits` + `MaxRAMPercentage=50` | Base correta para o HPA e JVM respeitando o limite do container |
| *Startup/readiness/liveness probes* + `preStop` + *graceful shutdown* | Pod só recebe tráfego quando pronto; *scale-in* e deploy não derrubam requisições |
| *Rolling update* com `maxUnavailable: 0` | Deploy sem indisponibilidade |
| Pool Hikari 10/réplica e `max_connections=100` | 6 réplicas × 10 conexões cabem no PostgreSQL |
| Paginação no banco + índice `(status, criada_em)` + `default_batch_fetch_size` | Fila de atendimento eficiente com volume alto (sem N+1) |
| Cadastros paginados e tempo médio calculado no banco | O uso de memória da API não cresce com o número de registros |
| Notificação assíncrona após *commit* | Lentidão do SMTP não aumenta o tempo de resposta |
| Webhook idempotente com HMAC | Parceiros externos podem reenviar notificações com segurança |
| Lock otimista (`@Version`) com repetição automática | Duas réplicas não aprovam/baixam estoque da mesma OS em duplicidade |
| Bloqueio da peça durante a baixa | Aprovações simultâneas com a mesma peça são atendidas enquanto houver saldo |
