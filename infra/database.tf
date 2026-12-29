resource "random_password" "banco" {
  length  = 24
  special = false
}

resource "kubernetes_secret_v1" "banco" {
  metadata {
    name      = "oficina-db-credentials"
    namespace = kubernetes_namespace_v1.oficina.metadata[0].name
    labels = {
      "app.kubernetes.io/name"      = "oficina-db"
      "app.kubernetes.io/component" = "database"
    }
  }

  data = {
    database = var.banco_nome
    username = var.banco_usuario
    password = random_password.banco.result
  }
}

resource "kubernetes_service_v1" "banco" {
  metadata {
    name      = "oficina-db"
    namespace = kubernetes_namespace_v1.oficina.metadata[0].name
    labels = {
      "app.kubernetes.io/name"      = "oficina-db"
      "app.kubernetes.io/component" = "database"
    }
  }

  spec {
    selector = {
      "app.kubernetes.io/name" = "oficina-db"
    }

    port {
      name        = "postgres"
      port        = 5432
      target_port = 5432
    }
  }
}

resource "kubernetes_stateful_set_v1" "banco" {
  metadata {
    name      = "oficina-db"
    namespace = kubernetes_namespace_v1.oficina.metadata[0].name
    labels = {
      "app.kubernetes.io/name"      = "oficina-db"
      "app.kubernetes.io/component" = "database"
    }
  }

  spec {
    service_name = kubernetes_service_v1.banco.metadata[0].name
    replicas     = 1

    selector {
      match_labels = {
        "app.kubernetes.io/name" = "oficina-db"
      }
    }

    template {
      metadata {
        labels = {
          "app.kubernetes.io/name"      = "oficina-db"
          "app.kubernetes.io/component" = "database"
        }
      }

      spec {
        container {
          name  = "postgres"
          image = var.banco_imagem
          args  = ["-c", "max_connections=${var.banco_max_conexoes}"]

          port {
            name           = "postgres"
            container_port = 5432
          }

          env {
            name = "POSTGRES_DB"
            value_from {
              secret_key_ref {
                name = kubernetes_secret_v1.banco.metadata[0].name
                key  = "database"
              }
            }
          }

          env {
            name = "POSTGRES_USER"
            value_from {
              secret_key_ref {
                name = kubernetes_secret_v1.banco.metadata[0].name
                key  = "username"
              }
            }
          }

          env {
            name = "POSTGRES_PASSWORD"
            value_from {
              secret_key_ref {
                name = kubernetes_secret_v1.banco.metadata[0].name
                key  = "password"
              }
            }
          }

          env {
            name  = "PGDATA"
            value = "/var/lib/postgresql/data/pgdata"
          }

          resources {
            requests = {
              cpu    = "250m"
              memory = "256Mi"
            }
            limits = {
              cpu    = "1"
              memory = "1Gi"
            }
          }

          readiness_probe {
            exec {
              command = ["sh", "-c", "pg_isready -U \"$POSTGRES_USER\" -d \"$POSTGRES_DB\""]
            }
            period_seconds    = 5
            failure_threshold = 6
          }

          liveness_probe {
            exec {
              command = ["sh", "-c", "pg_isready -U \"$POSTGRES_USER\" -d \"$POSTGRES_DB\""]
            }
            initial_delay_seconds = 30
            period_seconds        = 10
          }

          volume_mount {
            name       = "dados"
            mount_path = "/var/lib/postgresql/data"
          }
        }
      }
    }

    volume_claim_template {
      metadata {
        name = "dados"
      }

      spec {
        access_modes = ["ReadWriteOnce"]

        resources {
          requests = {
            storage = var.banco_armazenamento
          }
        }
      }
    }
  }

  wait_for_rollout = true

  timeouts {
    create = "5m"
    update = "5m"
  }
}
