# ADR 0002 — Arquitetura Hexagonal (Ports & Adapters)

**Status:** aceita (Fase 2) · substitui a decisão "anotações JPA no domínio" da Fase 1

## Contexto

Na Fase 1 o domínio carregava anotações JPA para evitar duplicar classes no MVP, os serviços de aplicação usavam
`@Service`/`@Transactional` e os controllers dependiam das classes concretas. Com a evolução do sistema (novas
unidades, webhook, e-mail, Kubernetes), o acoplamento a frameworks dificultaria trocar persistência ou canais de
notificação e deixaria os testes de regra de negócio dependentes do Spring.

## Decisão

- Adotar **Arquitetura Hexagonal** com a regra de dependência da Clean Architecture:
  `adapter → application → domain`, `infrastructure` como raiz de composição.
- Domínio em Java puro; entidades JPA próprias no adaptador de persistência, com mapeamento explícito.
- Portas de entrada (`port.in`, uma por caso de uso) e de saída (`port.out`: repositórios, `NotificadorCliente`,
  `PublicadorEventos`).
- Casos de uso marcados com anotações da própria aplicação (`@CasoDeUso`, `@SomenteLeitura`); a infraestrutura os
  registra como beans e aplica transações via AOP.
- Regras verificadas com **ArchUnit** no build.

## Alternativas consideradas

| Alternativa                                    | Por que não                                                                                                     |
|------------------------------------------------|-----------------------------------------------------------------------------------------------------------------|
| Manter camadas da Fase 1                       | Domínio acoplado ao ORM; não atende "separação adequada de camadas e dependências"                              |
| Clean Architecture com módulos Maven separados | Isolamento mais forte, porém mais *boilerplate* de build para um monólito pequeno; ArchUnit dá a mesma garantia |
| `@Transactional` direto nos casos de uso       | Simples, mas faz a aplicação depender do Spring                                                                 |

## Consequências

- (+) Casos de uso testados com repositórios em memória, sem Spring (testes rápidos).
- (+) Trocar SMTP por WhatsApp/SMS, ou PostgreSQL por outro banco, só exige um novo adaptador.
- (−) Mapeamento domínio ⇄ entidade JPA precisa ser mantido (coberto por testes de integração).
- (−) Mais arquivos (portas e adaptadores).
