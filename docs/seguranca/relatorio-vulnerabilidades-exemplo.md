# Relatório de análise de vulnerabilidades — Fase 2

- **Data da análise:** 29/12/2026 (a anterior, da Fase 1, é de 16/10/2026)
- **Ferramenta:** [Trivy](https://trivy.dev) 0.57.1 (dependências, segredos, más configurações e imagem de contêiner)
- **Alvos:** repositório (`app/pom.xml`, `app/Dockerfile`, `infra/` e `k8s/`) e imagem `oficina-api:local` (Alpine 3.24 + JRE 21)
- **Severidades consideradas:** MEDIUM, HIGH, CRITICAL
- **Saídas brutas:** [`trivy-fs.txt`](trivy-fs.txt) · [`trivy-image.txt`](trivy-image.txt)
- **Automação:** `.github/workflows/develop.yml` repete a análise a cada merge na `develop`, publica o resultado
  no GitHub Code Scanning (SARIF) e gera um relatório em Markdown no artefato `vulnerabilidades`; o CodeQL
  (`security-and-quality`) e o PMD fazem a análise estática do código Java (artefato `analise-estatica`).

## Como reproduzir

```bash
docker build -t oficina-api:local ./app
docker run --rm -v "$PWD:/src" aquasec/trivy:0.57.1 fs --scanners vuln,secret,misconfig --severity MEDIUM,HIGH,CRITICAL --skip-dirs /src/app/target /src
docker run --rm -v /var/run/docker.sock:/var/run/docker.sock aquasec/trivy:0.57.1 image --severity MEDIUM,HIGH,CRITICAL oficina-api:local
```

## Resultado

Situação **depois das correções** aplicadas nesta análise (listadas abaixo).

| Alvo                                    | CRITICAL | HIGH | MEDIUM |
|-----------------------------------------|----------|------|--------|
| Dependências do `app/pom.xml`           | 0        | 0    | 0      |
| Segredos no repositório                 | 0        | 0    | 0      |
| `app/Dockerfile` e `infra/` (Terraform) | 0        | 0    | 0      |
| `k8s/` (manifestos) | 0 | 1 | 6 |
| Imagem — pacotes Alpine                 | 0        | 0    | 0      |
| Imagem — bibliotecas Java               | 5        | 2    | 4      |

A contagem da imagem repete a CVE quando ela atinge mais de uma biblioteca: são **9 CVEs distintas**. A análise anterior
tinha 2; as demais foram publicadas depois dela ou passaram a ser apontadas agora.

### Correções aplicadas

| Ação                                                                                                                                | Onde                             | Efeito                               |
|-------------------------------------------------------------------------------------------------------------------------------------|----------------------------------|--------------------------------------|
| Tomcat embarcado 10.1.61 → **10.1.62**                                                                                              | `app/pom.xml` (`tomcat.version`) | Elimina a CVE-2026-118028 (CRITICAL) |
| Mailpit como não-root, sem escalonamento de privilégios, sem *capabilities*, sistema de arquivos somente leitura e `seccomp` padrão | `k8s/mailpit.yaml`               | Elimina 3 HIGH e 3 MEDIUM            |
| As mesmas restrições no teste de carga                                                                                              | `k8s/carga/job-k6.yaml`          | Elimina 3 HIGH e 3 MEDIUM            |

Depois das correções, os 125 testes passaram e o fluxo foi verificado no cluster local: 491 OS abertas pelo k6, nenhuma
requisição com falha e 491 e-mails entregues.

### Bibliotecas Java — análise de aplicabilidade

A aplicação usa apenas `@RestController` com JSON, sem *views*, SSE, WebFlux ou rotas funcionais, e todos os parâmetros dos
controllers são anotados (`@RequestBody`, `@RequestParam`, `@PathVariable`, `@RequestHeader`).

| CVE            | Severidade | Componente                                                                | Aplicável?      | Justificativa                                                                                                                                                                                                                 |
|----------------|------------|---------------------------------------------------------------------------|-----------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| CVE-2026-59414 | CRITICAL   | `spring-boot-autoconfigure` e `spring-boot-actuator-autoconfigure` 3.5.16 | **Não**         | Afeta regras criadas com `EndpointRequest`/`PathRequest`. O `SecurityConfig` usa padrões de caminho, e a regra final exige autenticação                                                                                       |
| CVE-2026-47884 | CRITICAL   | `spring-webmvc` 6.2.19                                                    | **Não**         | Exige `XsltView`                                                                                                                                                                                                              |
| CVE-2026-47890 | CRITICAL   | `spring-webmvc` 6.2.19                                                    | **Não**         | Exige SSE com *view fragments*                                                                                                                                                                                                |
| CVE-2026-59313 | CRITICAL   | `spring-webmvc` 6.2.19                                                    | **Não**         | Exige SSE com rotas funcionais                                                                                                                                                                                                |
| CVE-2026-59282 | HIGH       | `spring-beans` 6.2.19                                                     | **Não**         | Exige *data binding* de propriedades informadas pelo usuário; os corpos são lidos como JSON                                                                                                                                   |
| CVE-2026-47889 | HIGH       | `spring-web` 6.2.19                                                       | **Não**         | Exige WebFlux com Jetty 12                                                                                                                                                                                                    |
| CVE-2026-59273 | MEDIUM     | `spring-security-web` 6.5.11                                              | **Não**         | Exige `ELRequestMatcher` recebendo dados do usuário                                                                                                                                                                           |
| CVE-2026-59281 | MEDIUM     | `spring-web` 6.2.19                                                       | **Não**         | Exige erros de validação renderizados em HTML; a API responde JSON                                                                                                                                                            |
| CVE-2026-59276 | MEDIUM     | `spring-security-core` e `spring-security-web` 6.5.11                     | **A confirmar** | Comparação de valores sensíveis em tempo variável em "vários componentes". A senha usa BCrypt e o webhook compara em tempo constante (`MessageDigest.isEqual`), mas a lista de componentes afetados não foi conferida um a um |

As correções existem só no Spring Boot 4 (Spring Framework 7 e Spring Security 7) ou ainda não foram
publicadas. A versão em uso, 3.5.16, é a mais recente da linha 3.5.

### Manifestos Kubernetes

| Arquivo                                      | Apontamentos  | Avaliação                                                                                                               |
|----------------------------------------------|---------------|-------------------------------------------------------------------------------------------------------------------------|
| `k8s/mailpit.yaml` e `k8s/carga/job-k6.yaml` | 1 MEDIUM cada | Aceito: imagens públicas do Docker Hub (`axllent/mailpit`, `grafana/k6`), com versão fixada e usadas só na demonstração |
| `k8s/configmap.yaml`                         | 1 MEDIUM      | Falso positivo: aponta nomes de chaves como `JWT_EXPIRATION` e `SMTP_PORT`, que não são segredos                        |
| `k8s/deployment.yaml`                        | 1 MEDIUM      | Falso positivo: a tag da imagem é definida pelo `kustomization.yaml` (local) e pelo pipeline (SHA do commit)            |

O Deployment da API não tem apontamentos de permissão: roda como não-root, sem escalonamento de privilégios, com sistema de
arquivos somente leitura e sem *capabilities*.

A linha a mais em `k8s/` vem do Grafana, avaliado a seguir.

### Observabilidade

| Item | Avaliação |
|---|---|
| `k8s/observabilidade/grafana.yaml`: 1 HIGH e 2 MEDIUM | A imagem `grafana/otel-lgtm` exige root e escrita no próprio sistema de arquivos. Roda sem *capabilities*, sem escalonamento de privilégios e com `seccomp` |
| Imagem `grafana/otel-lgtm:0.44.0`: 165 HIGH e 145 MEDIUM, nenhuma CRITICAL | Aceito **só para demonstração**: reúne vários produtos, fica fora do pipeline e a porta é publicada apenas em `127.0.0.1` |
| Grafana sem login | Aceito só para demonstração, pelo mesmo motivo |
| CPF/CNPJ nas rotas do cliente (`?documento=`) | **Corrigido:** o coletor remove os parâmetros da URL antes de gravar os traces |

O agente OpenTelemetry não trouxe nenhuma vulnerabilidade nova para a imagem da API.

### Pendência recomendada

Planejar a migração para o **Spring Boot 4**, que concentra as correções restantes.

**Risco residual:** baixo para a demonstração, porque as CVEs dependem de recursos que a aplicação não usa, com a ressalva
da CVE-2026-59276.

## Controles de segurança da aplicação

| Controle                              | Implementação                                                                                                                                                                                                                                             |
|---------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Autenticação das APIs administrativas | JWT HS256 (`/api/auth/login`), validação de assinatura, expiração e emissor                                                                                                                                                                               |
| Autorização                           | Perfis `ADMIN` / `ATENDENTE`; `DELETE` restrito a `ADMIN`                                                                                                                                                                                                 |
| Acesso do cliente                     | OS + CPF/CNPJ do titular; documento divergente ⇒ 404 (não revela existência)                                                                                                                                                                              |
| Webhook de sistemas parceiros         | HMAC-SHA256 do corpo com segredo compartilhado, comparação em tempo constante; sem `WEBHOOK_SECRET` configurado, toda chamada é recusada; reenvio da mesma decisão não tem efeito                                                                         |
| Senhas                                | BCrypt; usuário inicial via variáveis de ambiente                                                                                                                                                                                                         |
| Segredos                              | Lidos de variáveis de ambiente; `.env` no `.gitignore`; senha do banco gerada pelo Terraform. O repositório traz **valores de demonstração** (`k8s/secret.yaml`, `.env.example` e *fallback* do pipeline), que precisam ser trocados fora da demonstração |
| Validação de entrada                  | Bean Validation + objetos de valor (`Documento`, `Placa`)                                                                                                                                                                                                 |
| Erros                                 | RFC 7807 sem stack trace                                                                                                                                                                                                                                  |
| Integridade de dados                  | Transações, `@Version` (lock otimista), `UNIQUE`/`CHECK`/FKs no banco                                                                                                                                                                                     |
| Contêiner da API                      | Usuário não-root (UID 10001), sistema de arquivos somente leitura, sem *capabilities*, `seccomp` padrão, imagem JRE Alpine com patches                                                                                                                    |
| Acesso ao cluster                     | Headlamp com conta somente leitura, sem acesso a Secrets; no cluster kind, portas publicadas só em `127.0.0.1`                                                                                                                                            |
| Cadeia de suprimentos                 | Trivy + CodeQL no GitHub Actions                                                                                                                                                                                                                          |

## Análise estática (CodeQL) — alertas tratados na Fase 1

| Alerta                                                                         | Severidade | Tratamento                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
|--------------------------------------------------------------------------------|------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `java/spring-disabled-csrf-protection` — CSRF desabilitado em `SecurityConfig` | High       | **Decisão intencional, justificada aqui.** CSRF explora credenciais que o navegador envia sozinho (cookies de sessão). A API é *stateless* (`SessionCreationPolicy.STATELESS`), não emite cookies e autentica apenas pelo cabeçalho `Authorization: Bearer`, que o navegador não anexa a requisições de outros sites. As rotas públicas do cliente exigem CPF/CNPJ, e o webhook exige assinatura HMAC. No Code Scanning, o alerta pode ser dispensado como *won't fix*; para o SonarQube Cloud (regra `java:S4502`), a linha é marcada com `// NOSONAR`. |
| `java/unused-parameter` — parâmetros não usados em `ApiExceptionHandler`       | Note       | **Corrigido:** os handlers de `OptimisticLockingFailureException` e de requisição mal formada não recebem mais a exceção, pois não a utilizam.                                                                                                                                                                                                                                                                                                                                                                                                           |

## Qualidade de código (SonarQube Cloud)

O job *Análise estática* do workflow 🔨 Develop envia o código e a cobertura do JaCoCo ao projeto
`Aruw_Oficina-Mecanica-2`, assim que o repositório for importado no SonarQube Cloud e o `SONAR_TOKEN` for cadastrado
([como configurar](../processo/github.md#sonarqube-cloud-gratuito-para-repositórios-públicos)). **Ainda não há medição da
Fase 2.**

No build, os 157 testes passam e a cobertura mínima de 80% em `domain` + `application` é verificada pelo JaCoCo.

## Histórico — Fase 1 (16/10/2026)

A primeira execução encontrou 9 CRITICAL, 25 HIGH e 27 MEDIUM nas bibliotecas da imagem. Foram atualizados Spring Boot
(3.5.7 → 3.5.16), driver PostgreSQL (42.7.14), Jackson (2.21.7), Tomcat (10.1.61), Log4j (2.25.5), commons-lang3 (3.18.0) e
springdoc (2.8.17), além dos pacotes do Alpine. Restaram as CVE-2026-47884 e CVE-2026-47890, que continuam na lista acima.
