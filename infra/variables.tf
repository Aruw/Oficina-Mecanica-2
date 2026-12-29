variable "criar_cluster" {
  description = "true: cria um cluster Kubernetes local com kind (Docker). false: usa um cluster existente do kubeconfig (Docker Desktop, minikube, EKS...)."
  type        = bool
  default     = true
}

variable "nome_cluster" {
  description = "Nome do cluster kind."
  type        = string
  default     = "oficina"
}

variable "imagem_no_kind" {
  description = "Imagem do nó do kind (define a versão do Kubernetes)."
  type        = string
  default     = "kindest/node:v1.33.1"
}

variable "kubeconfig_path" {
  description = "Cluster existente (criar_cluster = false): caminho do kubeconfig."
  type        = string
  default     = "~/.kube/config"
}

variable "kube_context" {
  description = "Cluster existente (criar_cluster = false): contexto do kubeconfig (ex.: docker-desktop). Vazio = contexto atual."
  type        = string
  default     = ""
}

variable "namespace" {
  description = "Namespace da aplicação e do banco."
  type        = string
  default     = "oficina"
}

variable "instalar_metrics_server" {
  description = "Instala o metrics-server (necessário para o HPA). Desligue se o cluster já tiver um."
  type        = bool
  default     = true
}

variable "instalar_headlamp" {
  description = "Instala o Headlamp, interface web de visualização do cluster (somente leitura). O pipeline desliga."
  type        = bool
  default     = true
}

variable "banco_nome" {
  description = "Nome do banco de dados da aplicação."
  type        = string
  default     = "oficina"
}

variable "banco_usuario" {
  description = "Usuário do PostgreSQL."
  type        = string
  default     = "oficina"
}

variable "banco_imagem" {
  description = "Imagem do PostgreSQL."
  type        = string
  default     = "postgres:16-alpine"
}

variable "banco_armazenamento" {
  description = "Tamanho do volume persistente do banco."
  type        = string
  default     = "1Gi"
}

variable "banco_max_conexoes" {
  description = "max_connections do PostgreSQL. Deve cobrir maxReplicas do HPA × DB_POOL_MAX (6 × 10) + folga."
  type        = number
  default     = 100
}
