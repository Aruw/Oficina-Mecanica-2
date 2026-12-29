output "kubeconfig" {
  description = "Kubeconfig do cluster kind criado (use: export KUBECONFIG=<valor>)."
  value       = var.criar_cluster ? kind_cluster.oficina[0].kubeconfig_path : pathexpand(var.kubeconfig_path)
}

output "namespace" {
  description = "Namespace da aplicação."
  value       = kubernetes_namespace_v1.oficina.metadata[0].name
}

output "banco_jdbc_url" {
  description = "URL JDBC do PostgreSQL dentro do cluster (usada no ConfigMap da API)."
  value       = "jdbc:postgresql://${kubernetes_service_v1.banco.metadata[0].name}:5432/${var.banco_nome}"
}

output "banco_secret" {
  description = "Secret com usuário e senha do banco (chaves username/password)."
  value       = kubernetes_secret_v1.banco.metadata[0].name
}

output "headlamp_token" {
  description = "Interface do cluster em http://localhost:8090: comando que gera o token de login (somente leitura, 24 h)."
  value       = var.instalar_headlamp ? "kubectl -n headlamp create token headlamp-leitura --duration=24h" : "Headlamp desligado (instalar_headlamp = false)"
}

output "proximo_passo" {
  description = "Comando para publicar a aplicação."
  value       = "kubectl apply -k ../k8s  (com KUBECONFIG apontando para o cluster)"
}
