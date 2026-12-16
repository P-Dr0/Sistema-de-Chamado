package br.inatel.chamados.integracao;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LocalEquipamentoIntegracaoTest extends IntegracaoTest {

    private long criarLocal(String nome) throws Exception {
        String json = mockMvc.perform(post("/api/locais").with(csrf()).with(comoAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"" + nome + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.nome").value(nome))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(json, "$.id").longValue();
    }

    @Test
    void deveCadastrarEListarLocaisEmOrdemAlfabetica() throws Exception {
        criarLocal("Sala 101");
        criarLocal("Laboratório 3");

        mockMvc.perform(get("/api/locais"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nome").value("Laboratório 3"))
                .andExpect(jsonPath("$[1].nome").value("Sala 101"));
    }

    @Test
    void deveCadastrarEquipamentoVinculadoAoLocalEListar() throws Exception {
        long localId = criarLocal("Sala 101");

        mockMvc.perform(post("/api/equipamentos").with(csrf()).with(comoAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Projetor", "marca": "Epson", "numeroSerie": "SN123",
                                 "local": {"id": %d}}
                                """.formatted(localId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.numeroSerie").value("SN123"))
                .andExpect(jsonPath("$.local.id").value(localId));

        mockMvc.perform(get("/api/equipamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Projetor"))
                .andExpect(jsonPath("$[0].local.id").value(localId));
    }

    @Test
    void listasDevemComecarVazias() throws Exception {
        mockMvc.perform(get("/api/locais"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/equipamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private void postarLocalInvalido(String json, String mensagem) throws Exception {
        mockMvc.perform(post("/api/locais").with(csrf()).with(comoAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(mensagem));
    }

    private void postarEquipamentoInvalido(String json, String mensagem) throws Exception {
        mockMvc.perform(post("/api/equipamentos").with(csrf()).with(comoAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(mensagem));
    }

    @Test
    void deveRecusarLocalSemNome() throws Exception {
        postarLocalInvalido("{}", "Nome do local é obrigatório.");
        postarLocalInvalido("{\"nome\": \"   \"}", "Nome do local é obrigatório.");

        mockMvc.perform(get("/api/locais"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deveRecusarLocalComNomeRepetido() throws Exception {
        criarLocal("Sala 101");

        postarLocalInvalido("{\"nome\": \"Sala 101\"}", "Já existe um local com o nome \"Sala 101\".");
        postarLocalInvalido("{\"nome\": \"  sala 101 \"}", "Já existe um local com o nome \"sala 101\".");

        mockMvc.perform(get("/api/locais"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void respostaDoEquipamentoDeveTrazerOLocalCompleto() throws Exception {
        long localId = criarLocal("Sala 101");

        mockMvc.perform(post("/api/equipamentos").with(csrf()).with(comoAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Projetor", "numeroSerie": "SN123", "local": {"id": %d}}
                                """.formatted(localId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.local.nome").value("Sala 101"));
    }

    @Test
    void deveRecusarEquipamentoComLocalInexistente() throws Exception {
        postarEquipamentoInvalido("""
                {"nome": "Projetor", "numeroSerie": "SN123", "local": {"id": 9999}}
                """, "Local não encontrado com id: 9999");
    }

    @Test
    void deveRecusarEquipamentoSemLocal() throws Exception {
        postarEquipamentoInvalido("""
                {"nome": "Projetor", "numeroSerie": "SN123"}
                """, "Local do equipamento é obrigatório.");
    }

    @Test
    void deveRecusarEquipamentoSemNomeOuNumeroDeSerie() throws Exception {
        long localId = criarLocal("Sala 101");

        postarEquipamentoInvalido("""
                {"numeroSerie": "SN123", "local": {"id": %d}}
                """.formatted(localId), "Nome do equipamento é obrigatório.");
        postarEquipamentoInvalido("""
                {"nome": "Projetor", "numeroSerie": " ", "local": {"id": %d}}
                """.formatted(localId), "Número de série do equipamento é obrigatório.");

        mockMvc.perform(get("/api/equipamentos"))
                .andExpect(jsonPath("$.length()").value(0));
    }
}
