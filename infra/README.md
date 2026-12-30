# Infraestrutura como Código (Terraform)

Provisiona o **cluster Kubernetes** e o **banco de dados** da oficina. Por padrão cria um cluster local com
[kind](https://kind.sigs.k8s.io/) (Kubernetes em contêineres Docker) — sem custo e idêntico no notebook e no
pipeline do GitHub Actions. Também funciona com um cluster já existente (`criar_cluster = false`).

## Recursos criados

| Recurso Terraform | Tipo | O que é |
|---|---|---|
| `kind_cluster.oficina` | Cluster Kubernetes (kind) | 1 nó *control-plane* + 2 *workers*, Kubernetes v1.33. Mapeia `localhost:8080 → NodePort 30080` (API), `localhost:8025 → 30025` (Mailpit), `localhost:8090 → 30090` (Headlamp) e `localhost:3000 → 30030` (Grafana). Grava o kubeconfig em `infra/.kube/oficina.yaml` |
| `helm_release.metrics_server` | Helm chart `metrics-server` 3.12.2 (kube-system) | Fornece métricas de CPU/memória dos pods para o **Horizontal Pod Autoscaler** |
| `helm_release.headlamp` + namespace, conta e papéis de leitura ([headlamp.tf](headlamp.tf)) | Helm chart `headlamp` 0.47.0 (namespace `headlamp`) | Interface web para visualizar o cluster, **somente leitura** e sem acesso a Secrets |
| `kubernetes_namespace_v1.oficina` | Namespace | `oficina`, onde ficam a API e o banco |
| `random_password.banco` | Senha aleatória | 24 caracteres, nunca versionada |
| `kubernetes_secret_v1.banco` | Secret `oficina-db-credentials` | `database`, `username`, `password` — consumido pelo PostgreSQL e pela API |
| `kubernetes_service_v1.banco` | Service `oficina-db` (ClusterIP :5432) | Endereço estável do banco: `jdbc:postgresql://oficina-db:5432/oficina` |
| `kubernetes_stateful_set_v1.banco` | StatefulSet `oficina-db` + PVC `dados` (1 Gi) | PostgreSQL 16 com volume persistente, *probes* `pg_isready` e `max_connections` dimensionado para o HPA |

O esquema do banco é criado/migrado pela própria API (Flyway) na inicialização.

## Variáveis

| Variável | Padrão | Descrição |
|---|---|---|
| `criar_cluster` | `true` | `false` usa o cluster do kubeconfig (Docker Desktop, minikube, EKS…) |
| `nome_cluster` | `oficina` | Nome do cluster kind |
| `imagem_no_kind` | `kindest/node:v1.33.1` | Versão do Kubernetes |
| `kubeconfig_path` / `kube_context` | `~/.kube/config` / atual | Cluster existente |
| `namespace` | `oficina` | Namespace da aplicação |
| `instalar_metrics_server` | `true` | Desligue se o cluster já tiver metrics-server |
| `instalar_headlamp` | `true` | Interface web do cluster; o pipeline usa `false` |
| `banco_nome` / `banco_usuario` | `oficina` / `oficina` | Banco e usuário |
| `banco_imagem` | `postgres:16-alpine` | Imagem do PostgreSQL |
| `banco_armazenamento` | `1Gi` | Tamanho do volume |
| `banco_max_conexoes` | `100` | Deve cobrir `maxReplicas (6) × DB_POOL_MAX (10)` + folga |

Exemplo: [terraform.tfvars.example](terraform.tfvars.example).

As versões exatas dos providers ficam em [.terraform.lock.hcl](.terraform.lock.hcl), versionado para que o notebook e o
pipeline usem as mesmas. Para atualizá-las: `terraform init -upgrade`.

## Como aplicar

Pré-requisitos: Docker em execução, Terraform ≥ 1.6, kubectl.

```bash
cd infra
terraform init
terraform plan
terraform apply
export KUBECONFIG="$(terraform output -raw kubeconfig)"     # PowerShell: $env:KUBECONFIG = (terraform output -raw kubeconfig)
kubectl get nodes
kubectl -n oficina get statefulset,svc,secret
```

Em seguida publique a aplicação com `kubectl apply -k ../k8s` (veja o [README principal](../README.md#com-kubernetes)).

## Visualizar o cluster (Headlamp)

Abra http://localhost:8090 e cole o token gerado por:

```bash
kubectl -n headlamp create token headlamp-leitura --duration=24h
```

A conta só lê: não altera nem apaga recursos e não vê Secrets. Em clusters sem o mapeamento de portas do kind:
`kubectl -n headlamp port-forward svc/headlamp 8090:80`.

## Cluster existente e remoção

Cluster existente (ex.: Kubernetes do Docker Desktop):

```bash
terraform apply -var criar_cluster=false -var kube_context=docker-desktop
```

Destruir tudo:

```bash
terraform destroy
```

## No pipeline

O job **Deploy** de [.github/workflows/ci-cd.yml](../.github/workflows/ci-cd.yml) executa estes mesmos arquivos em
duas etapas — `terraform apply -target=kind_cluster.oficina` (cluster) e `terraform apply` (banco + metrics-server) —
antes de aplicar os manifestos de `/k8s`. O estado é local ao runner (cluster efêmero de validação). Para um ambiente
permanente, configure um *backend* remoto (ex.: S3 + DynamoDB ou Terraform Cloud) em `versions.tf`.

## Evolução para nuvem

A separação "cluster" × "recursos dentro do cluster" permite trocar o kind por um cluster gerenciado sem mudar a
aplicação: substituir `kind_cluster` por, por exemplo, o módulo `terraform-aws-modules/eks/aws` e o StatefulSet do
PostgreSQL por `aws_db_instance` (RDS), mantendo o Secret `oficina-db-credentials` e o Service/endpoint usados pela API.
