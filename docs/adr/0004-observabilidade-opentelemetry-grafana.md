# ADR 0004 — Observabilidade com OpenTelemetry e Grafana

**Status:** aceita (Fase 2)

## Contexto

Com várias réplicas e escala automática, olhar o log de um pod não basta para entender o que acontece. É preciso ver logs,
métricas e traces de todos os pods em um só lugar, sem acoplar o domínio a ferramentas de monitoramento
([ADR 0002](0002-arquitetura-hexagonal.md)).

## Decisão

- **Instrumentação:** agente Java do **OpenTelemetry** (2.34.0), incluído na imagem da API e ligado pelo ConfigMap. Nenhuma
  classe da aplicação muda. Os principais casos de uso aparecem nos traces por configuração
  (`OTEL_INSTRUMENTATION_METHODS_INCLUDE`).
- **Coleta e visualização:** imagem `grafana/otel-lgtm`, que reúne em **um pod** o coletor OpenTelemetry, Loki (logs),
  Prometheus (métricas), Tempo (traces) e Grafana.
- **Painel:** versionado em `k8s/observabilidade/painel-oficina.json` e carregado na inicialização.
- As verificações de saúde do Kubernetes (`/actuator`) são descartadas dos traces pelo coletor,
  que também remove os parâmetros da URL, porque as rotas do cliente levam o CPF/CNPJ.
- No pipeline, o Grafana não é instalado e o agente fica desligado (`OTEL_JAVAAGENT_ENABLED=false`).

## Alternativas consideradas

| Alternativa | Por que não |
|---|---|
| Bibliotecas do OpenTelemetry ou Micrometer no código | Exigem dependências e configuração na aplicação |
| Um pod para cada ferramenta | Mais próximo de produção, porém complexo demais para a demonstração |
| Serviço pago (Datadog, New Relic, Grafana Cloud) | Custo e conta externa para os avaliadores. O protocolo é o mesmo, então a troca é só de endereço |

## Consequências

- (+) Uma requisição pode ser acompanhada do HTTP até o banco e o e-mail assíncrono.
- (+) Se o Grafana estiver fora do ar, a API continua funcionando; só os dados de observabilidade se perdem.
- (−) O agente consome mais memória: o pod passou de 768Mi para 1Gi, e o heap foi limitado a 50% para o HPA continuar
  reduzindo as réplicas.
- (−) A API demora mais para iniciar: de cerca de 28 s para 36 a 81 s nos testes, conforme a carga do cluster.
- (−) A imagem `otel-lgtm` é feita para demonstração: os dados ficam em armazenamento temporário, e o Grafana abre sem login. Em
  produção, usar componentes separados, com autenticação e armazenamento persistente.
