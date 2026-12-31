# Oficina Mecânica — Sistema Integrado de Atendimento e Execução de Serviços (Fase 2)

[![CI/CD](https://github.com/Aruw/Oficina-Mecanica-2/actions/workflows/ci-cd.yml/badge.svg)](https://github.com/Aruw/Oficina-Mecanica-2/actions/workflows/ci-cd.yml)
[![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=Aruw_Oficina-Mecanica-2&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=Aruw_Oficina-Mecanica-2)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=Aruw_Oficina-Mecanica-2&metric=coverage)](https://sonarcloud.io/summary/new_code?id=Aruw_Oficina-Mecanica-2)
[![Bugs](https://sonarcloud.io/api/project_badges/measure?project=Aruw_Oficina-Mecanica-2&metric=bugs)](https://sonarcloud.io/summary/new_code?id=Aruw_Oficina-Mecanica-2)
[![Vulnerabilities](https://sonarcloud.io/api/project_badges/measure?project=Aruw_Oficina-Mecanica-2&metric=vulnerabilities)](https://sonarcloud.io/summary/new_code?id=Aruw_Oficina-Mecanica-2)
[![Code Smells](https://sonarcloud.io/api/project_badges/measure?project=Aruw_Oficina-Mecanica-2&metric=code_smells)](https://sonarcloud.io/summary/new_code?id=Aruw_Oficina-Mecanica-2)

Back-end da Fase 2 do curso **SOAT — Software Architecture (FIAP)**.

> 📹 **Vídeo da entrega:** `<COLE AQUI O LINK DO YOUTUBE/VIMEO>`
> 🧭 **Documentação DDD:** [docs/ddd](docs/ddd/README.md) · [Board no Miro (Fase 1)](https://miro.com/app/board/uXjVEToLmPQ=/)

## Identificação

| Curso | Fase | Grupo | Integrante | RM | Discord |
|---|---|---|---|---|---|
| SOAT — Software Architecture | 2 | 18 | André Wada Gromann | RM377153 | wadaruw |

## Sobre o repositório

O enunciado pede que a Fase 2 seja entregue no mesmo repositório da Fase 1. Apesar disso, preferi criar um repositório
separado para esta fase.

O projeto da Fase 1 está disponível em: https://github.com/Aruw/Oficina-Mecanica

## Objetivo

Evoluir o sistema da oficina criado na Fase 1 para suportar mais unidades e picos de atendimento, com código mais
organizado, infraestrutura automatizada e escala automática.

## Solução

API REST monolítica que mantém tudo o que existia na Fase 1 (ordens de serviço, clientes, veículos, serviços, estoque e
acompanhamento pelo cliente) e acrescenta:

- **Consulta de status da OS**, pela oficina e pelo cliente.
- **Aprovação de orçamento por sistema externo**, com um webhook assinado.
- **Fila de atendimento** ordenada por prioridade, sem as OS finalizadas ou entregues.
- **E-mail ao cliente** a cada mudança de status.
- **Execução em Kubernetes**, com escala automática de 2 a 6 réplicas.
- **Observabilidade** com OpenTelemetry e Grafana: logs, métricas e traces.
- **Infraestrutura com Terraform** e **deploy automatizado** com GitHub Actions.

## Arquitetura

**Arquitetura Hexagonal**: o domínio e os casos de uso não dependem de frameworks. Detalhes em
[docs/arquitetura.md](docs/arquitetura.md).

| Camada | Pacote (`com.aruw.oficina`) | Papel |
|---|---|---|
| Domínio | `domain` | Agregados, objetos de valor, eventos e regras de negócio |
| Aplicação | `application` | Casos de uso e portas de entrada e saída |
| Adaptadores de entrada | `adapter.in.web` | API REST, webhook e validação |
| Adaptadores de saída | `adapter.out` | Banco (JPA), e-mail e eventos |
| Infraestrutura | `infrastructure` | Configuração, transações e segurança JWT |

### Componentes da aplicação

```mermaid
flowchart LR
    IN["Entrada<br/>API REST e webhook"] --> UC["Aplicação<br/>casos de uso"] --> DOM["Domínio<br/>regras de negócio"]
    UC --> PORT(["Portas de saída"])
    OUT["Saída<br/>banco, e-mail e eventos"] -. implementa .-> PORT
```

### Infraestrutura provisionada

```mermaid
flowchart LR
    U([Usuário / Sistema externo]) --> SVC[Service]
    subgraph K8S["Cluster Kubernetes (kind), criado pelo Terraform"]
        SVC --> API["API<br/>2 a 6 pods"]
        HPA{{HPA}} -. escala .-> API
        MS[metrics-server] -. métricas .-> HPA
        API --> DB[(PostgreSQL)]
        API --> MAIL["Mailpit<br/>(e-mails)"]
        API -. OpenTelemetry .-> GRAF["Grafana<br/>(logs, métricas e traces)"]
    end
```

### Fluxo de deploy

```mermaid
flowchart LR
    P([push]) --> T[Build e testes] --> I[Imagem Docker] --> TF[Terraform:<br/>cluster e banco] --> K[Deploy no<br/>Kubernetes] --> S[Smoke test]
```

O deploy da pipeline usa um cluster temporário, criado no próprio GitHub Actions e descartado no final.

## Tecnologias

Java 21 · Spring Boot 3.5 · PostgreSQL 16 · Flyway · Swagger/OpenAPI · JUnit 5, Mockito, ArchUnit e JaCoCo · Docker ·
Kubernetes (kind) · Terraform · OpenTelemetry · Grafana · Headlamp · k6 · Mailpit · GitHub Actions (CI/CD, CodeQL, PMD, SonarQube Cloud e Trivy).

## Pré-requisitos

- **Docker** e **Docker Compose**, para subir a aplicação localmente.
- **Terraform 1.6+** e **kubectl**, para o Kubernetes.
- **JDK 21+** e **Maven 3.9+**, para rodar ou testar sem Docker.

## Execução

### Com Docker Compose

```bash
cp .env.example .env
docker compose up -d --build
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health
- E-mails enviados: http://localhost:8025

Para parar: `docker compose down` (adicione `-v` para apagar o banco).

### Com Kubernetes

Pare o Docker Compose antes, porque os dois usam as mesmas portas.

```bash
# 1. Cria o cluster, o banco, o metrics-server e o Headlamp
cd infra
terraform init
terraform apply
export KUBECONFIG="$(terraform output -raw kubeconfig)"   # PowerShell: $env:KUBECONFIG = (terraform output -raw kubeconfig)
cd ..

# 2. Gera a imagem e carrega nos nós do cluster
docker build -t oficina-api:local ./app
for no in oficina-control-plane oficina-worker oficina-worker2; do
  docker save oficina-api:local | docker exec -i "$no" ctr -n k8s.io images import -
done

# 3. Publica a aplicação
kubectl apply -k k8s
kubectl -n oficina rollout status deployment/oficina-api
```

A API e os e-mails ficam nos mesmos endereços do Docker Compose. O painel do cluster (Headlamp) fica em
http://localhost:8090; o token de acesso é gerado com `kubectl -n headlamp create token headlamp-leitura`.

O **Grafana** fica em http://localhost:3000 e já abre no painel da oficina, sem login. O primeiro início demora alguns
minutos, porque a imagem tem cerca de 1 GB.

Para ver a **escala automática**:

```bash
kubectl apply -k k8s/carga                       # simula 40 usuários abrindo OS
kubectl -n oficina get hpa oficina-api --watch   # acompanhe as réplicas subindo
kubectl delete -k k8s/carga
```

Para remover tudo: `terraform -chdir=infra destroy`. Mais detalhes em [infra/README.md](infra/README.md).

### Observabilidade

A API é instrumentada pelo agente Java do OpenTelemetry, sem mudança no código, e envia os dados para um único pod com
tudo o que é preciso para consultá-los:

| Sinal | Onde fica | O que mostra |
|---|---|---|
| Logs | Loki | Mensagens da API, com o pod e o trace de origem |
| Métricas | Prometheus | Requisições, tempo de resposta, erros, CPU, memória e conexões com o banco |
| Traces | Tempo | O caminho de cada requisição: caso de uso, consultas ao banco e envio do e-mail |

No painel, clique em um **Trace ID** para ver a requisição passo a passo. Os dados são de demonstração e se perdem quando
o pod reinicia.

### Localmente (sem Docker para a API)

```bash
docker compose up -d db mailpit
cd app
DB_USERNAME=oficina DB_PASSWORD=oficina-local \
JWT_SECRET=troque-este-segredo-local-com-32-caracteres-ou-mais \
ADMIN_USERNAME=admin ADMIN_PASSWORD=admin123 \
WEBHOOK_SECRET=troque-este-segredo-do-webhook \
NOTIFICACAO_EMAIL_HABILITADO=true \
mvn spring-boot:run
```

## Testes

```bash
cd app
mvn verify
```

Executa **157 testes** (unitários, de integração e de arquitetura) e exige **cobertura mínima de 80%** em `domain` e
`application`. A cobertura atual é de 100% das linhas nas duas camadas.

## Documentação da API

- Swagger UI: http://localhost:8080/swagger-ui.html
- Collection do Postman: [docs/api/oficina.postman_collection.json](docs/api/oficina.postman_collection.json). Execute
  primeiro **0. Autenticação → Login (admin)**; o token é salvo automaticamente.

Principais rotas:

| Método | Rota | Descrição |
|---|---|---|
| POST | `/api/auth/login` | Obtém o token JWT |
| CRUD | `/api/admin/clientes`, `/veiculos`, `/servicos`, `/pecas` | Gestão administrativa, com listas paginadas |
| POST | `/api/admin/ordens-servico` | Abre OS |
| GET | `/api/admin/ordens-servico?pagina=1&tamanho=20` | Fila de atendimento, paginada |
| GET | `/api/admin/ordens-servico/{id}/status` | Status da OS |
| POST | `/api/admin/ordens-servico/{id}/diagnostico` · `/orcamento` · `/finalizacao` · `/entrega` | Ciclo de vida |
| GET | `/api/public/ordens-servico/{id}/status?documento=` | Cliente consulta o status |
| POST | `/api/public/ordens-servico/{id}/orcamento/aprovacao` · `/rejeicao` | Cliente decide o orçamento |
| POST | `/api/webhooks/orcamentos` | Sistema externo informa a decisão do orçamento |

## Autenticação e credenciais de demonstração

| Usuário | Senha | Perfil |
|---|---|---|
| `admin` | `admin123` | ADMIN |

> Credenciais apenas para demonstração. Em qualquer outro ambiente, defina valores próprios.

- **`/api/admin/**`**: token JWT no cabeçalho `Authorization: Bearer <token>` (no Swagger, botão **Authorize**).
- **`/api/public/**`**: sem token; o cliente informa o número da OS e o próprio CPF/CNPJ.
- **`/api/webhooks/**`**: assinatura HMAC-SHA256 do corpo no cabeçalho `X-Assinatura`. A collection do Postman já calcula.

## Estrutura do repositório

```
.
├── app/                    # aplicação Spring Boot e Dockerfile
├── infra/                  # Terraform: cluster, banco, metrics-server e Headlamp
├── k8s/                    # manifestos Kubernetes, observabilidade e teste de carga
├── docs/                   # arquitetura, decisões, DDD, API, segurança e processo
├── .github/                # pipelines (ci-cd, develop e release)
├── docker-compose.yml
└── .env.example
```

## Documentação

- Arquitetura e decisões de escalabilidade: [docs/arquitetura.md](docs/arquitetura.md)
- DDD (Event Storming, diagramas, linguagem ubíqua): [docs/ddd](docs/ddd/README.md)
- Decisões: [banco de dados](docs/adr/0001-banco-de-dados.md) ·
  [arquitetura hexagonal](docs/adr/0002-arquitetura-hexagonal.md) ·
  [Kubernetes e Terraform](docs/adr/0003-kubernetes-kind-terraform.md) ·
  [observabilidade](docs/adr/0004-observabilidade-opentelemetry-grafana.md)
- Infraestrutura: [infra/README.md](infra/README.md)
- Análise de vulnerabilidades: [docs/seguranca](docs/seguranca/relatorio-vulnerabilidades-exemplo.md)
- Pipelines, versões e branches: [docs/processo/github.md](docs/processo/github.md)

## Demonstração

### Painel do Grafana

O sistema durante um teste de carga: a CPU sobe, novas réplicas entram no ar (de 2 para 6) e o tempo de resposta volta a cair.

![Painel do Grafana com requisições, tempo de resposta, réplicas, CPU, traces e logs](docs/imagens/grafana-painel.png)

### Trace de uma requisição

A aprovação de um orçamento, do pedido até o banco: caso de uso, baixa de estoque e consultas SQL.

![Trace da aprovação de um orçamento, com o caso de uso, a baixa de estoque e as consultas SQL](docs/imagens/grafana-trace.png)

### Cluster no Headlamp

As seis réplicas da API durante a carga, junto com o banco, o Mailpit e o Grafana.

![Lista de pods com seis réplicas da API, banco, Mailpit e Grafana](docs/imagens/headlamp-pods.png)

### E-mail ao cliente

O orçamento enviado ao cliente, com o valor e a orientação para aprovar ou recusar.

![E-mail ao cliente com o valor do orçamento e a orientação para aprovar ou recusar](docs/imagens/mailpit-orcamento.png)

### Documentação da API

![Swagger com as rotas de autenticação, cliente e cadastros](docs/imagens/swagger.png)
