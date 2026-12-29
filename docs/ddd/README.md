# Documentação DDD

O modelo de domínio nasceu na Fase 1 e continua valendo na Fase 2. O que mudou foi a organização do código, que passou
para a **Arquitetura Hexagonal**, e a entrada de três regras novas: decisão do orçamento por **notificação externa**
(webhook), registro do **canal da decisão** e **aviso ao cliente por e-mail** a cada mudança de status.

| Artefato                                                           | Arquivo                                                                                                                                           | Situação                     |
|--------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------|
| Event Storming (3 fluxos)                                          | [event-storming.md](event-storming.md)                                                                                                            | Atualizado para a Fase 2     |
| Diagramas (contextos, agregados, estados, sequências, arquitetura) | [diagramas.md](diagramas.md)                                                                                                                      | Atualizado para a Fase 2     |
| Linguagem Ubíqua e glossário                                       | [linguagem-ubiqua.md](linguagem-ubiqua.md)                                                                                                        | Atualizado para a Fase 2     |
| Quadro no Miro                                                     | [Board](https://miro.com/app/board/uXjVEToLmPQ=/?share_link_id=864403710496) · [PDF](<Miro - Oficina Mecânica - DDD (Tech Challenge Fase 1).pdf>) | Registro histórico da Fase 1 |
| PDFs exportados                                                    | [event-storming.pdf](event-storming.pdf) · [diagramas.pdf](diagramas.pdf)                                                                         | Registro histórico da Fase 1 |

> Em caso de diferença entre os arquivos, valem os documentos `.md`.

## Relação entre a documentação e o código

Pacote base: `app/src/main/java/com/aruw/oficina`.

| Conceito DDD                     | Elemento                                                                                               | Implementação                                                                                          |
|----------------------------------|--------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------|
| Bounded Context (core)           | Ordem de Serviço                                                                                       | `domain/ordemservico`, `application/ordemservico`                                                      |
| Bounded Context                  | Estoque                                                                                                | `domain/estoque`, `application/estoque`                                                                |
| Bounded Context                  | Catálogo                                                                                               | `domain/catalogo`, `application/catalogo`                                                              |
| Bounded Context                  | Atendimento                                                                                            | `domain/cliente`, `domain/veiculo`, `application/cliente`, `application/veiculo`                       |
| Bounded Context (genérico)       | Identidade e Acesso                                                                                    | `infrastructure/security`                                                                              |
| Raiz de agregado                 | OrdemServico, Cliente, Veiculo, Servico, Peca                                                          | estendem `domain/shared/AggregateRoot`, que acumula os eventos                                         |
| Entidade interna                 | ItemServico, ItemPeca                                                                                  | `domain/ordemservico`: `record`s com identidade, só alterados via `OrdemServico`                       |
| Registro de movimentação         | MovimentacaoEstoque                                                                                    | `domain/estoque/MovimentacaoEstoque` (`record`)                                                        |
| Objeto de valor                  | Documento (CPF/CNPJ), Placa                                                                            | `domain/shared`: imutáveis, validados na criação, igualdade por valor                                  |
| Objeto de valor                  | Orcamento, MudancaStatus                                                                               | `domain/ordemservico`: `record`s; `aprovar(canal)` e `rejeitar(motivo, canal)` retornam nova instância |
| Evento de domínio                | OrdemServicoAberta, StatusOrdemServicoAlterado, OrcamentoGerado, OrcamentoAprovado, OrcamentoRejeitado | `domain/ordemservico/evento`                                                                           |
| Evento de domínio                | EstoqueAbaixoDoMinimo                                                                                  | `domain/estoque/evento`                                                                                |
| Política                         | Gerar orçamento ⇒ Aguardando aprovação                                                                 | `OrdemServico.gerarOrcamento()`                                                                        |
| Política                         | Abertura ou mudança de status ⇒ avisar o cliente                                                       | `adapter/out/notificacao/NotificacaoStatusListener` → `NotificarClienteUseCase`                        |
| Política                         | Aprovar ⇒ Em execução + baixar estoque                                                                 | `DecisaoOrcamentoService` + `BaixaEstoque` (mesma transação)                                           |
| Política                         | Rejeitar ⇒ Finalizada sem execução                                                                     | `OrdemServico.rejeitarOrcamento(motivo, canal)`                                                        |
| Política                         | Decisão externa repetida ⇒ não aplicar de novo                                                         | `DecisaoOrcamentoService.registrarDecisaoExterna()`                                                    |
| Política                         | Saldo ≤ mínimo ⇒ alerta                                                                                | `Peca.darBaixa()` registra `EstoqueAbaixoDoMinimo`                                                     |
| Regra de transição               | Máquina de estados                                                                                     | `StatusOrdemServico.proximosPermitidos()`                                                              |
| Regra de ordenação               | Fila de atendimento                                                                                    | `OrdemServico.ORDEM_DE_ATENDIMENTO`                                                                    |
| Repositório (porta de saída)     | ClienteRepository, OrdemServicoRepository…                                                             | interfaces em `application/<contexto>/port/out`                                                        |
| Repositório (adaptador)          | JPA                                                                                                    | `adapter/out/persistence/*PersistenceAdapter`, com entidades próprias em `entity/`                     |
| Casos de uso (portas de entrada) | AbrirOrdemServicoUseCase, DecidirOrcamentoUseCase…                                                     | interfaces em `application/<contexto>/port/in`                                                         |
| Serviço de aplicação             | Implementação dos casos de uso                                                                         | `application/**/*Service`, anotados com `@CasoDeUso`                                                   |
| Modelo de leitura                | Detalhe, resumo e status da OS, tempo médio                                                            | `OrdemServicoDetalhe`, `OrdemServicoResumo`, `SituacaoOrdemServico`, `TempoMedioExecucao`              |
| Open Host Service                | API do cliente                                                                                         | `adapter/in/web/publico/AcompanhamentoController` (`/api/public/**`)                                   |
| Open Host Service                | Notificação de sistemas parceiros                                                                      | `adapter/in/web/webhook/WebhookOrcamentoController` (`/api/webhooks/orcamentos`)                       |
| Comandos                         | Endpoints `POST`                                                                                       | `adapter/in/web/ordemservico/OrdemServicoController`                                                   |

O lock otimista (`@Version`) fica nas entidades JPA do adaptador de persistência, fora do domínio.

## Testes que verificam as regras documentadas

| Regra                                                                    | Teste                             |
|--------------------------------------------------------------------------|-----------------------------------|
| Validação de CPF/CNPJ (inclusive alfanumérico)                           | `DocumentoTest`                   |
| Validação de placa antiga/Mercosul                                       | `PlacaTest`                       |
| Transições de status e regras do orçamento                               | `OrdemServicoTest`                |
| Fila de atendimento e canal da decisão                                   | `OrdemServicoFase2Test`           |
| Estoque nunca negativo / alerta de mínimo                                | `PecaTest`                        |
| Abertura de OS, baixa de estoque, decisão pelos três canais, notificação | `OrdemServicoCasosDeUsoTest`      |
| Tempo médio de execução                                                  | `MetricasServiceTest`             |
| Assinatura do webhook                                                    | `VerificadorAssinaturaTest`       |
| Conteúdo do e-mail                                                       | `EmailNotificadorClienteTest`     |
| Domínio e aplicação sem dependência de frameworks                        | `ArquiteturaHexagonalTest`        |
| Fluxo completo ponta a ponta via API                                     | `integration/OrdemServicoFluxoIT` |
| Fila de atendimento e webhook via API                                    | `integration/FilaEWebhookIT`      |
