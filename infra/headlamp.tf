locals {
  headlamp = var.instalar_headlamp ? 1 : 0
}

resource "kubernetes_namespace_v1" "headlamp" {
  count = local.headlamp

  metadata {
    name = "headlamp"
  }
}

resource "helm_release" "headlamp" {
  count = local.headlamp

  name       = "headlamp"
  repository = "https://kubernetes-sigs.github.io/headlamp/"
  chart      = "headlamp"
  version    = "0.47.0"
  namespace  = kubernetes_namespace_v1.headlamp[0].metadata[0].name
  wait       = true
  timeout    = 300

  values = [yamlencode({
    clusterRoleBinding = { create = false }
    service            = { type = "NodePort", nodePort = 30090 }
    resources = {
      requests = { cpu = "50m", memory = "64Mi" }
      limits   = { cpu = "500m", memory = "256Mi" }
    }
  })]
}

resource "kubernetes_service_account_v1" "headlamp_leitura" {
  count = local.headlamp

  metadata {
    name      = "headlamp-leitura"
    namespace = kubernetes_namespace_v1.headlamp[0].metadata[0].name
  }
}

resource "kubernetes_cluster_role_binding_v1" "headlamp_view" {
  count = local.headlamp

  metadata {
    name = "headlamp-leitura-view"
  }

  role_ref {
    api_group = "rbac.authorization.k8s.io"
    kind      = "ClusterRole"
    name      = "view"
  }

  subject {
    kind      = "ServiceAccount"
    name      = kubernetes_service_account_v1.headlamp_leitura[0].metadata[0].name
    namespace = kubernetes_namespace_v1.headlamp[0].metadata[0].name
  }
}

resource "kubernetes_cluster_role_v1" "headlamp_cluster" {
  count = local.headlamp

  metadata {
    name = "headlamp-leitura-cluster"
  }

  rule {
    api_groups = [""]
    resources  = ["nodes", "persistentvolumes"]
    verbs      = ["get", "list", "watch"]
  }

  rule {
    api_groups = ["storage.k8s.io"]
    resources  = ["storageclasses"]
    verbs      = ["get", "list", "watch"]
  }
}

resource "kubernetes_cluster_role_binding_v1" "headlamp_cluster" {
  count = local.headlamp

  metadata {
    name = "headlamp-leitura-cluster"
  }

  role_ref {
    api_group = "rbac.authorization.k8s.io"
    kind      = "ClusterRole"
    name      = kubernetes_cluster_role_v1.headlamp_cluster[0].metadata[0].name
  }

  subject {
    kind      = "ServiceAccount"
    name      = kubernetes_service_account_v1.headlamp_leitura[0].metadata[0].name
    namespace = kubernetes_namespace_v1.headlamp[0].metadata[0].name
  }
}
