# ADR 0003 — Kubernetes local (kind) provisionado com Terraform

**Status:** aceita (Fase 2)

## Contexto

O enunciado pede Terraform para provisionar o cluster Kubernetes (local ou nuvem) e o banco, e um pipeline que faça o
deploy no cluster. O projeto é acadêmico, sem orçamento de nuvem, e precisa ser reproduzível pelos avaliadores.

## Decisão

- **Cluster:** kind (Kubernetes em contêineres Docker) criado pelo provider `tehcyx/kind`, com 3 nós e mapeamento de
  portas para `localhost`. Variável `criar_cluster = false` permite usar qualquer cluster existente.
- **Banco:** PostgreSQL 16 em StatefulSet com PVC, Service e Secret com senha aleatória — tudo via provider
  `hashicorp/kubernetes`.
- **Autoscaling:** metrics-server instalado via Helm pelo Terraform; HPA (`autoscaling/v2`) por CPU e memória nos
  manifestos de `/k8s`.
- **Manifestos da aplicação:** YAML puro com kustomize em `/k8s` (o pipeline só troca a tag da imagem e os Secrets).
- **CI/CD:** o job de deploy cria um cluster kind **efêmero** no runner, aplica o Terraform (cluster → banco) e os
  manifestos, e faz *smoke test* — validação completa do deploy a cada push em `main`/`develop`, sem custo.

## Alternativas consideradas

| Alternativa                       | Por que não (agora)                                                                                       |
|-----------------------------------|-----------------------------------------------------------------------------------------------------------|
| EKS + RDS (AWS)                   | Custo contínuo e credenciais de nuvem para avaliadores; o desenho já permite migrar (ver infra/README.md) |
| minikube                          | Não é gerenciável pelo Terraform de forma tão direta quanto o kind                                        |
| Banco fora do cluster (só Docker) | Não demonstra o "deploy do banco de dados" no cluster pedido pelo enunciado                               |

## Consequências

- (+) Mesmo código de IaC no notebook e no pipeline; custo zero.
- (+) Demonstra HPA real (metrics-server) e deploy completo no vídeo.
- (−) O cluster do pipeline é descartado ao fim do job (é validação, não ambiente permanente).
- (−) PostgreSQL em StatefulSet de réplica única: adequado à demonstração; em produção, preferir serviço gerenciado
  (RDS/Cloud SQL) com backup e alta disponibilidade.
