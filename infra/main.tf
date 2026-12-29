resource "kind_cluster" "oficina" {
  count = var.criar_cluster ? 1 : 0

  name            = var.nome_cluster
  node_image      = var.imagem_no_kind
  kubeconfig_path = abspath("${path.module}/.kube/${var.nome_cluster}.yaml")
  wait_for_ready  = true

  kind_config {
    kind        = "Cluster"
    api_version = "kind.x-k8s.io/v1alpha4"

    node {
      role = "control-plane"

      extra_port_mappings {
        container_port = 30080
        host_port      = 8080
        listen_address = "127.0.0.1"
      }

      extra_port_mappings {
        container_port = 30025
        host_port      = 8025
        listen_address = "127.0.0.1"
      }

      extra_port_mappings {
        container_port = 30090
        host_port      = 8090
        listen_address = "127.0.0.1"
      }

      extra_port_mappings {
        container_port = 30030
        host_port      = 3000
        listen_address = "127.0.0.1"
      }
    }

    node {
      role = "worker"
    }

    node {
      role = "worker"
    }
  }
}

resource "kubernetes_namespace_v1" "oficina" {
  metadata {
    name = var.namespace
    labels = {
      "app.kubernetes.io/name"    = "oficina"
      "app.kubernetes.io/part-of" = "oficina-mecanica"
    }
  }
}

resource "helm_release" "metrics_server" {
  count = var.instalar_metrics_server ? 1 : 0

  name       = "metrics-server"
  repository = "https://kubernetes-sigs.github.io/metrics-server/"
  chart      = "metrics-server"
  version    = "3.12.2"
  namespace  = "kube-system"
  wait       = true
  timeout    = 300

  values = [yamlencode({
    # kind/Docker Desktop usam certificados autoassinados nos kubelets
    args = ["--kubelet-insecure-tls", "--metric-resolution=15s"]
  })]
}
