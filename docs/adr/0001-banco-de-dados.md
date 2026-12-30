# ADR 0001 — Banco de dados: PostgreSQL

- **Status:** aceito na Fase 1 e **mantido na Fase 2**
- **Atualização na Fase 2:** o banco continua o mesmo; mudou a forma de acesso, com o domínio sem JPA
  ([ADR 0002](0002-arquitetura-hexagonal.md)), e a implantação em Kubernetes ([ADR 0003](0003-kubernetes-kind-terraform.md))

## Contexto

O núcleo do sistema é a **Ordem de Serviço**, que reúne cliente, veículo, itens de serviço, peças/insumos,
orçamento e histórico de status. Os fluxos principais exigem **consistência forte**:

- aprovar um orçamento precisa, **na mesma operação**, mudar o status da OS, baixar o estoque de vários
  itens e registrar as movimentações — ou nada disso pode acontecer;
- o saldo de estoque **nunca** pode ficar negativo, mesmo com duas OS sendo aprovadas ao mesmo tempo;
- CPF/CNPJ e placa precisam ser **únicos**;
- a gestão precisa de consultas agregadas (listagens por status, tempo médio de execução).

## Decisão

Usar **PostgreSQL 16** como banco relacional, com:

- **Transações ACID** por caso de uso: a aplicação marca a classe com `@CasoDeUso` e a infraestrutura aplica a
  transação por AOP (`CasosDeUsoConfig`);
- **Restrições no banco** como segunda linha de defesa: `UNIQUE` (documento, placa, código da peça),
  `CHECK (quantidade_estoque >= 0)` e chaves estrangeiras;
- **Lock otimista** (`@Version`) nas entidades JPA do adaptador de persistência para evitar aprovação dupla da mesma OS;
- **Bloqueio da linha da peça** (`SELECT ... FOR UPDATE`) durante a baixa, para que aprovações concorrentes esperem a vez;
- **Índice `(status, criada_em)`** para a fila de atendimento e **pool de 10 conexões por réplica**, dimensionado para o HPA
  (6 réplicas × 10 cabem em `max_connections = 100`);
- **Flyway** para versionar o esquema (`app/src/main/resources/db/migration`);
- **H2 em modo PostgreSQL** apenas nos testes automatizados, executando as mesmas migrações.

## Alternativas consideradas

| Opção                 | Por que não                                                                                                                                                                                                                                         |
|-----------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| MongoDB (documento)   | A OS caberia bem em um documento, mas a baixa de estoque envolve **vários agregados** (OS + N peças). Transações multi-documento existem, porém são menos naturais e exigem replica set; unicidade e integridade referencial ficariam na aplicação. |
| MySQL                 | Atenderia, mas o PostgreSQL oferece `CHECK` constraints confiáveis, tipo `UUID` nativo, `TIMESTAMP WITH TIME ZONE` e melhor suporte a consultas analíticas para métricas futuras.                                                                   |
| H2/SQLite em produção | Não adequados para ambiente multiusuário nem para execução em contêiner com persistência real.                                                                                                                                                      |

## Consequências

- ✅ Integridade garantida no banco e na aplicação; rollback automático em qualquer falha do fluxo.
- ✅ Esquema evolutivo e reprodutível (Flyway) — o mesmo script roda local, no Docker e nos testes.
- ✅ A mesma imagem oficial `postgres:16-alpine` roda no `docker-compose` e no Kubernetes (StatefulSet criado pelo Terraform).
- ⚠️ O domínio não conhece JPA, então o adaptador de persistência mantém entidades próprias e converte de/para o domínio —
  mais classes em troca de independência do ORM (ver [arquitetura](../arquitetura.md#refatoração-fase-1--fase-2)).
- ⚠️ Banco em réplica única no cluster: adequado à demonstração; em produção, preferir um serviço gerenciado.
