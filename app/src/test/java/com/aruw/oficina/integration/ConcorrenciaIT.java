package com.aruw.oficina.integration;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ConcorrenciaIT extends IntegrationTestSupport {

    private static final String ORDENS = "/api/admin/ordens-servico";
    private static final String TROCA_OLEO = "7b1e2f00-0000-4000-8000-000000000001";
    private static final int SIMULTANEAS = 8;

    private Map<String, Object> novaOs(String cpf, String placa, List<Map<String, Object>> pecas) {
        return Map.of(
                "cliente", Map.of("documento", cpf, "nome", "Cliente simultâneo"),
                "veiculo", Map.of("placa", placa, "marca", "VW", "modelo", "Gol", "ano", 2018),
                "servicos", List.of(Map.of("servicoId", TROCA_OLEO)),
                "pecas", pecas);
    }

    private String novaPeca(int saldo) throws Exception {
        return ler(postAdmin("/api/admin/pecas", Map.of("codigo", "CONC-" + placaAleatoria() + cpfAleatorio(),
                "nome", "Peça concorrida", "tipo", "PECA", "precoUnitario", 10, "quantidadeEstoque", saldo,
                "estoqueMinimo", 0)).andExpect(status().isCreated())).get("id").asText();
    }

    private String aguardandoAprovacao(List<Map<String, Object>> pecas) throws Exception {
        String id = ler(postAdmin(ORDENS, novaOs(cpfAleatorio(), placaAleatoria(), pecas))
                .andExpect(status().isCreated())).get("id").asText();
        postAdmin(ORDENS + "/" + id + "/diagnostico", null).andExpect(status().isOk());
        postAdmin(ORDENS + "/" + id + "/orcamento", null).andExpect(status().isOk());
        return id;
    }

    private int aprovar(String id) throws Exception {
        return statusDe(ORDENS + "/" + id + "/orcamento/aprovacao", null);
    }

    private int statusDe(String url, Object corpo) throws Exception {
        return postAdmin(url, corpo).andReturn().getResponse().getStatus();
    }

    private List<Integer> aoMesmoTempo(List<Callable<Integer>> chamadas) throws Exception {
        token();
        CountDownLatch largada = new CountDownLatch(1);
        try (ExecutorService threads = Executors.newFixedThreadPool(chamadas.size())) {
            List<Future<Integer>> respostas = new ArrayList<>();
            for (Callable<Integer> chamada : chamadas) {
                respostas.add(threads.submit(() -> {
                    largada.await();
                    return chamada.call();
                }));
            }
            largada.countDown();
            List<Integer> status = new ArrayList<>();
            for (Future<Integer> resposta : respostas) {
                status.add(resposta.get(30, TimeUnit.SECONDS));
            }
            return status;
        }
    }

    @Test
    void aprovacoesSimultaneasDaMesmaPecaSaoAtendidasEnquantoHouverSaldo() throws Exception {
        String peca = novaPeca(SIMULTANEAS);
        List<Callable<Integer>> aprovacoes = new ArrayList<>();
        for (int i = 0; i < SIMULTANEAS + 2; i++) {
            String id = aguardandoAprovacao(List.of(Map.of("pecaId", peca, "quantidade", 1)));
            aprovacoes.add(() -> aprovar(id));
        }

        List<Integer> status = aoMesmoTempo(aprovacoes);

        assertThat(status).filteredOn(s -> s == 200).hasSize(SIMULTANEAS);
        assertThat(status).filteredOn(s -> s == 409).hasSize(2);
        getAdmin("/api/admin/pecas/" + peca).andExpect(jsonPath("$.quantidadeEstoque").value(0));
    }

    @Test
    void pecasEmOrdemInvertidaNaoTravamAsAprovacoes() throws Exception {
        Map<String, Object> a = Map.of("pecaId", novaPeca(50), "quantidade", 1);
        Map<String, Object> b = Map.of("pecaId", novaPeca(50), "quantidade", 1);
        List<Callable<Integer>> aprovacoes = new ArrayList<>();
        for (int i = 0; i < SIMULTANEAS; i++) {
            String id = aguardandoAprovacao(i % 2 == 0 ? List.of(a, b) : List.of(b, a));
            aprovacoes.add(() -> aprovar(id));
        }

        assertThat(aoMesmoTempo(aprovacoes)).containsOnly(200);
    }

    @Test
    void aprovacoesSimultaneasDaMesmaOsBaixamOEstoqueUmaVez() throws Exception {
        String peca = novaPeca(10);
        String id = aguardandoAprovacao(List.of(Map.of("pecaId", peca, "quantidade", 1)));

        List<Integer> status = aoMesmoTempo(java.util.Collections.nCopies(SIMULTANEAS, () -> aprovar(id)));

        assertThat(status).filteredOn(s -> s == 200).hasSize(1);
        assertThat(status).filteredOn(s -> s == 409).hasSize(SIMULTANEAS - 1);
        getAdmin("/api/admin/pecas/" + peca).andExpect(jsonPath("$.quantidadeEstoque").value(9));
    }

    @Test
    void aberturasSimultaneasDoMesmoClienteNovoCadastramUmaVez() throws Exception {
        for (int rodada = 0; rodada < 3; rodada++) {
            String cpf = cpfAleatorio();
            Map<String, Object> os = novaOs(cpf, placaAleatoria(), List.of());

            List<Integer> status = aoMesmoTempo(java.util.Collections.nCopies(SIMULTANEAS, () -> statusDe(ORDENS, os)));

            assertThat(status).containsOnly(201);
            getAdmin("/api/admin/clientes?documento=" + cpf).andExpect(status().isOk());
        }
    }

    @Test
    void quantidadeExageradaERecusadaSemTravarAOs() throws Exception {
        String peca = novaPeca(5);
        String id = ler(postAdmin(ORDENS, novaOs(cpfAleatorio(), placaAleatoria(),
                List.of(Map.of("pecaId", peca, "quantidade", 1))))).get("id").asText();
        String base = ORDENS + "/" + id;

        postAdmin(base + "/pecas", Map.of("pecaId", peca, "quantidade", Integer.MAX_VALUE)).andExpect(status().isConflict());
        postAdmin(base + "/servicos", Map.of("servicoId", TROCA_OLEO, "quantidade", 1_001)).andExpect(status().isBadRequest());
        postAdmin(base + "/diagnostico", null).andExpect(status().isOk());
        postAdmin(base + "/orcamento", null).andExpect(jsonPath("$.orcamento.valorTotal").value(90.0));
    }
}
