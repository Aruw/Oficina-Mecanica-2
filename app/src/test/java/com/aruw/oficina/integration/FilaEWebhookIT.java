package com.aruw.oficina.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FilaEWebhookIT extends IntegrationTestSupport {

    private static final String SEGREDO = "segredo-webhook-de-teste";
    private static final String TROCA_OLEO = "7b1e2f00-0000-4000-8000-000000000001";
    private static final String FILTRO = "8c2f3a00-0000-4000-8000-000000000002";

    private String abrirOs() throws Exception {
        return abrirOs(FILTRO);
    }

    private String abrirOs(String peca) throws Exception {
        Map<String, Object> corpo = Map.of(
                "cliente", Map.of("documento", cpfAleatorio(), "nome", "Cliente IT", "email", "it@email.com"),
                "veiculo", Map.of("placa", placaAleatoria(), "marca", "VW", "modelo", "Gol", "ano", 2018),
                "servicos", List.of(Map.of("servicoId", TROCA_OLEO)),
                "pecas", List.of(Map.of("pecaId", peca, "quantidade", 1)));
        return ler(postAdmin("/api/admin/ordens-servico", corpo).andExpect(status().isCreated())).get("id").asText();
    }

    private String aguardandoAprovacao() throws Exception {
        return aguardandoAprovacao(FILTRO);
    }

    private String aguardandoAprovacao(String peca) throws Exception {
        String id = abrirOs(peca);
        postAdmin("/api/admin/ordens-servico/" + id + "/diagnostico", null);
        postAdmin("/api/admin/ordens-servico/" + id + "/orcamento", null);
        return id;
    }

    private ResultActions webhook(String corpo, String assinatura) throws Exception {
        var requisicao = post("/api/webhooks/orcamentos").contentType(MediaType.APPLICATION_JSON).content(corpo);
        if (assinatura != null) {
            requisicao.header("X-Assinatura", assinatura);
        }
        return mvc.perform(requisicao);
    }

    private static String assinar(String corpo) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SEGREDO.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(corpo.getBytes(StandardCharsets.UTF_8)));
    }

    private static String decisao(String id, String decisao) {
        return "{\"ordemServicoId\":\"" + id + "\",\"decisao\":\"" + decisao + "\"}";
    }

    @Test
    void filaDeAtendimentoTrazApenasOsEmAndamentoNaOrdemDePrioridade() throws Exception {
        String recebida = abrirOs();
        String emExecucao = aguardandoAprovacao();
        postAdmin("/api/admin/ordens-servico/" + emExecucao + "/orcamento/aprovacao", null);
        String aguardando = aguardandoAprovacao();
        String finalizada = aguardandoAprovacao();
        postAdmin("/api/admin/ordens-servico/" + finalizada + "/orcamento/rejeicao", Map.of("motivo", "Caro"));

        JsonNode fila = ler(getAdmin("/api/admin/ordens-servico?tamanho=100").andExpect(status().isOk()));
        List<String> ids = new ArrayList<>();
        List<String> status = new ArrayList<>();
        fila.forEach(os -> {
            ids.add(os.get("id").asText());
            status.add(os.get("status").asText());
        });

        assertThat(ids).doesNotContain(finalizada).contains(recebida, emExecucao, aguardando);
        assertThat(ids.indexOf(emExecucao)).isLessThan(ids.indexOf(aguardando));
        assertThat(ids.indexOf(aguardando)).isLessThan(ids.indexOf(recebida));
        assertThat(status).doesNotContain("FINALIZADA", "ENTREGUE");
        assertThat(status).isSortedAccordingTo((a, b) -> Integer.compare(prioridade(a), prioridade(b)));

        getAdmin("/api/admin/ordens-servico/" + finalizada + "/status").andExpect(jsonPath("$.status").value("FINALIZADA"));
    }

    @Test
    void filaDeAtendimentoPaginadaNaoRepeteNemPerdeOs() throws Exception {
        for (int i = 0; i < 3; i++) {
            abrirOs();
            aguardandoAprovacao();
        }
        List<String> filaCompleta = ids(getAdmin("/api/admin/ordens-servico?tamanho=100"));

        var primeira = getAdmin("/api/admin/ordens-servico?pagina=1&tamanho=4")
                .andExpect(status().isOk())
                .andExpect(header().string("X-Total-Count", String.valueOf(filaCompleta.size())));
        int paginas = Integer.parseInt(primeira.andReturn().getResponse().getHeader("X-Total-Pages"));
        List<String> somaDasPaginas = new ArrayList<>();
        for (int pagina = 1; pagina <= paginas; pagina++) {
            List<String> itens = ids(getAdmin("/api/admin/ordens-servico?tamanho=4&pagina=" + pagina));
            assertThat(itens).hasSizeBetween(1, 4);
            somaDasPaginas.addAll(itens);
        }

        assertThat(somaDasPaginas).containsExactlyElementsOf(filaCompleta);
        assertThat(ids(getAdmin("/api/admin/ordens-servico?tamanho=4&pagina=" + (paginas + 1)))).isEmpty();
    }

    @Test
    void filaDeAtendimentoRecusaPaginacaoInvalida() throws Exception {
        for (String parametro : List.of("pagina=0", "tamanho=0", "tamanho=101", "pagina=abc")) {
            getAdmin("/api/admin/ordens-servico?" + parametro).andExpect(status().isBadRequest());
        }
    }

    private List<String> ids(ResultActions resposta) throws Exception {
        List<String> ids = new ArrayList<>();
        ler(resposta).forEach(os -> ids.add(os.get("id").asText()));
        return ids;
    }

    private static int prioridade(String status) {
        return List.of("EM_EXECUCAO", "AGUARDANDO_APROVACAO", "EM_DIAGNOSTICO", "RECEBIDA").indexOf(status);
    }

    @Test
    void webhookAprovaOrcamentoDeFormaIdempotente() throws Exception {
        String id = aguardandoAprovacao();
        String corpo = decisao(id, "APROVADO");

        webhook(corpo, assinar(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_EXECUCAO"))
                .andExpect(jsonPath("$.jaProcessada").value(false));
        webhook(corpo, assinar(corpo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jaProcessada").value(true));

        getAdmin("/api/admin/ordens-servico/" + id)
                .andExpect(jsonPath("$.orcamento.canalDecisao").value("NOTIFICACAO_EXTERNA"));

        String recusa = decisao(id, "RECUSADO");
        webhook(recusa, assinar(recusa))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ORCAMENTO_JA_DECIDIDO"));
    }

    @Test
    void webhookInformaOMotivoDoConflito() throws Exception {
        String peca = ler(postAdmin("/api/admin/pecas", Map.of("codigo", "WH-" + System.nanoTime(), "nome", "Última unidade",
                "tipo", "PECA", "precoUnitario", 10, "quantidadeEstoque", 1, "estoqueMinimo", 0))).get("id").asText();
        String primeira = aguardandoAprovacao(peca);
        String segunda = aguardandoAprovacao(peca);
        String semOrcamento = abrirOs(peca);
        String aprovaPrimeira = decisao(primeira, "APROVADO");
        String aprovaSegunda = decisao(segunda, "APROVADO");
        String aprovaSemOrcamento = decisao(semOrcamento, "APROVADO");

        webhook(aprovaPrimeira, assinar(aprovaPrimeira)).andExpect(status().isOk());
        webhook(aprovaSegunda, assinar(aprovaSegunda))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ESTOQUE_INSUFICIENTE"));
        webhook(aprovaSemOrcamento, assinar(aprovaSemOrcamento))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("STATUS_NAO_PERMITE"));
    }

    @Test
    void webhookRecusaOrcamento() throws Exception {
        String id = aguardandoAprovacao();
        String corpo = "{\"ordemServicoId\":\"" + id + "\",\"decisao\":\"RECUSADO\",\"motivo\":\"Preço alto\"}";
        webhook(corpo, assinar(corpo)).andExpect(jsonPath("$.status").value("FINALIZADA"));
        getAdmin("/api/admin/ordens-servico/" + id).andExpect(jsonPath("$.orcamento.observacao").value("Preço alto"));
    }

    @Test
    void webhookRejeitaAssinaturaInvalidaECorpoInvalido() throws Exception {
        String id = aguardandoAprovacao();
        String corpo = decisao(id, "APROVADO");
        webhook(corpo, null).andExpect(status().isUnauthorized());
        webhook(corpo, assinar("{}")).andExpect(status().isUnauthorized());
        getAdmin("/api/admin/ordens-servico/" + id + "/status").andExpect(jsonPath("$.status").value("AGUARDANDO_APROVACAO"));

        String semDecisao = "{\"ordemServicoId\":\"" + id + "\"}";
        webhook(semDecisao, assinar(semDecisao)).andExpect(status().isBadRequest());
        for (String invalido : List.of("nao-e-json", "null")) {
            webhook(invalido, assinar(invalido)).andExpect(status().isBadRequest());
        }
        String inexistente = decisao("00000000-0000-0000-0000-000000000000", "APROVADO");
        webhook(inexistente, assinar(inexistente)).andExpect(status().isNotFound());
    }
}
