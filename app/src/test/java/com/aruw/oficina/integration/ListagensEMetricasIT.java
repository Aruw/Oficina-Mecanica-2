package com.aruw.oficina.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ListagensEMetricasIT extends IntegrationTestSupport {

    private static final String ORDENS = "/api/admin/ordens-servico";

    @Autowired
    private JdbcTemplate banco;

    private String novoCliente(String nome) throws Exception {
        return id(postAdmin("/api/admin/clientes", Map.of("nome", nome, "documento", cpfAleatorio())));
    }

    private String novaPeca(int saldo, int minimo) throws Exception {
        return id(postAdmin("/api/admin/pecas", Map.of("codigo", "LISTA-" + System.nanoTime(), "nome", "Item",
                "tipo", "PECA", "precoUnitario", 10, "quantidadeEstoque", saldo, "estoqueMinimo", minimo)));
    }

    private String id(ResultActions criacao) throws Exception {
        return ler(criacao.andExpect(status().isCreated())).get("id").asText();
    }

    private List<String> idsDeTodasAsPaginas(String url, int tamanho) throws Exception {
        List<String> ids = new ArrayList<>();
        for (int pagina = 1; ; pagina++) {
            JsonNode itens = ler(getAdmin(url + "pagina=" + pagina + "&tamanho=" + tamanho).andExpect(status().isOk()));
            itens.forEach(item -> ids.add(item.get("id").asText()));
            if (itens.size() < tamanho) {
                return ids;
            }
        }
    }

    @Test
    void clientesDeMesmoNomeAparecemUmaVezSoEntreAsPaginas() throws Exception {
        List<String> criados = List.of(novoCliente("Homônimo"), novoCliente("Homônimo"), novoCliente("Homônimo"));

        List<String> listados = idsDeTodasAsPaginas("/api/admin/clientes?", 2);

        assertThat(listados).doesNotHaveDuplicates().containsAll(criados);
        getAdmin("/api/admin/clientes?tamanho=1").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(header().string("X-Total-Count", String.valueOf(listados.size())))
                .andExpect(header().string("X-Total-Pages", String.valueOf(listados.size())));
    }

    @Test
    void veiculosDoClienteSaoPaginadosPorPlaca() throws Exception {
        String cliente = novoCliente("Frota");
        for (int i = 0; i < 3; i++) {
            postAdmin("/api/admin/veiculos", Map.of("placa", placaAleatoria(), "marca", "VW", "modelo", "Gol",
                    "ano", 2020, "clienteId", cliente)).andExpect(status().isCreated());
        }
        String url = "/api/admin/veiculos?clienteId=" + cliente;

        assertThat(ler(getAdmin(url)).findValuesAsText("placa")).hasSize(3).isSorted();
        getAdmin(url + "&pagina=2&tamanho=2").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(header().string("X-Total-Count", "3")).andExpect(header().string("X-Total-Pages", "2"));
    }

    @Test
    void pecaComSaldoIgualAoMinimoEntraNoFiltroDeEstoqueBaixo() throws Exception {
        String noMinimo = novaPeca(5, 5);
        String acima = novaPeca(6, 5);
        assertThat(idsDeTodasAsPaginas("/api/admin/pecas?abaixoDoMinimo=true&", 50)).contains(noMinimo)
                .doesNotContain(acima);
        assertThat(idsDeTodasAsPaginas("/api/admin/pecas?", 50)).contains(noMinimo, acima);
    }

    @Test
    void movimentacoesVemDasMaisRecentesParaAsMaisAntigas() throws Exception {
        String peca = novaPeca(1, 0);
        postAdmin("/api/admin/pecas/" + peca + "/entradas", Map.of("quantidade", 7)).andExpect(status().isOk());
        getAdmin("/api/admin/pecas/" + peca + "/movimentacoes?tamanho=1").andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].quantidade").value(7)).andExpect(header().string("X-Total-Count", "2"));
    }

    @Test
    void recusaPaginacaoForaDosLimites() throws Exception {
        for (String cadastro : List.of("clientes", "veiculos", "servicos", "pecas")) {
            getAdmin("/api/admin/" + cadastro + "?pagina=0").andExpect(status().isBadRequest());
            getAdmin("/api/admin/" + cadastro + "?tamanho=101").andExpect(status().isBadRequest());
        }
    }

    @Test
    void tempoMedioPorServicoContaUmaVezCadaOsExecutada() throws Exception {
        String servico = id(postAdmin("/api/admin/servicos",
                Map.of("nome", "Retífica", "preco", 100, "tempoEstimadoMinutos", 120)));
        osFinalizada(90, servico, servico);
        osFinalizada(45, servico);
        String recusada = osComOrcamento(servico);
        postAdmin(recusada + "/orcamento/rejeicao", null).andExpect(status().isOk());

        JsonNode metricas = ler(getAdmin(ORDENS + "/metricas/tempo-medio-execucao").andExpect(status().isOk()));

        assertThat(metricas.get("ordensConsideradas").asLong()).isGreaterThanOrEqualTo(2);
        assertThat(metricas.get("mediaGeralMinutos").isNumber()).isTrue();
        assertThat(metricas.get("porServico")).filteredOn(s -> s.get("servicoId").asText().equals(servico))
                .singleElement().satisfies(s -> {
                    assertThat(s.get("nome").asText()).isEqualTo("Retífica");
                    assertThat(s.get("ordensConsideradas").asLong()).isEqualTo(2);
                    assertThat(s.get("mediaMinutos").asDouble()).isEqualTo(67.5);
                    assertThat(s.get("tempoEstimadoMinutos").asInt()).isEqualTo(120);
                });
    }

    private String osComOrcamento(String... servicos) throws Exception {
        String os = ORDENS + "/" + id(postAdmin(ORDENS, Map.of(
                "cliente", Map.of("documento", cpfAleatorio(), "nome", "Cliente"),
                "veiculo", Map.of("placa", placaAleatoria(), "marca", "VW", "modelo", "Gol", "ano", 2018),
                "servicos", Stream.of(servicos).map(s -> Map.of("servicoId", s)).toList())));
        postAdmin(os + "/diagnostico", null).andExpect(status().isOk());
        postAdmin(os + "/orcamento", null).andExpect(status().isOk());
        return os;
    }

    private void osFinalizada(int minutos, String... servicos) throws Exception {
        String os = osComOrcamento(servicos);
        postAdmin(os + "/orcamento/aprovacao", null).andExpect(status().isOk());
        postAdmin(os + "/finalizacao", null).andExpect(status().isOk());
        banco.update("update ordens_servico set execucao_iniciada_em = timestamp with time zone '2026-01-10 08:00:00+00',"
                + " finalizada_em = timestamp with time zone '2026-01-10 08:00:00+00' + " + minutos
                + " * interval '1' minute where id = ?", UUID.fromString(os.substring(ORDENS.length() + 1)));
    }

    @Test
    void formatoDiferenteDeJsonResponde406() throws Exception {
        mvc.perform(get("/api/admin/pecas").header("Authorization", "Bearer " + token())
                        .accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable()).andExpect(jsonPath("$.title").value("Formato não disponível"));
    }

    @Test
    void textoComCaractereNuloResponde400() throws Exception {
        postAdmin("/api/admin/clientes", Map.of("nome", "a\u0000b", "documento", cpfAleatorio()))
                .andExpect(status().isBadRequest());
    }
}
