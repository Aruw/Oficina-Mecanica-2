locals {
  cluster = var.criar_cluster ? kind_cluster.oficina[0] : null
}

provider "kubernetes" {
  host                   = var.criar_cluster ? local.cluster.endpoint : null
  cluster_ca_certificate = var.criar_cluster ? local.cluster.cluster_ca_certificate : null
  client_certificate     = var.criar_cluster ? local.cluster.client_certificate : null
  client_key             = var.criar_cluster ? local.cluster.client_key : null
  config_path            = var.criar_cluster ? null : pathexpand(var.kubeconfig_path)
  config_context         = var.criar_cluster || var.kube_context == "" ? null : var.kube_context
}

provider "helm" {
  kubernetes {
    host                   = var.criar_cluster ? local.cluster.endpoint : null
    cluster_ca_certificate = var.criar_cluster ? local.cluster.cluster_ca_certificate : null
    client_certificate     = var.criar_cluster ? local.cluster.client_certificate : null
    client_key             = var.criar_cluster ? local.cluster.client_key : null
    config_path            = var.criar_cluster ? null : pathexpand(var.kubeconfig_path)
    config_context         = var.criar_cluster || var.kube_context == "" ? null : var.kube_context
  }
}
