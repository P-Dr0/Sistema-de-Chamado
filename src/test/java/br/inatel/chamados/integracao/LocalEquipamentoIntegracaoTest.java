package br.inatel.chamados.integracao;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LocalEquipamentoIntegracaoTest extends IntegracaoTest {

    private long criarLocal(String nome) throws Exception {
        String json = mockMvc.perform(post("/locais")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"" + nome + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.nome").value(nome))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.<Number>read(json, "$.id").longValue();
    }

    @Test
    void deveCadastrarEListarLocais() throws Exception {
        criarLocal("Sala 101");
        criarLocal("Laboratório 3");

        mockMvc.perform(get("/locais"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nome").value("Sala 101"))
                .andExpect(jsonPath("$[1].nome").value("Laboratório 3"));
    }

    @Test
    void deveCadastrarEquipamentoVinculadoAoLocalEListar() throws Exception {
        long localId = criarLocal("Sala 101");

        mockMvc.perform(post("/equipamentos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome": "Projetor", "marca": "Epson", "numeroSerie": "SN123",
                                 "local": {"id": %d}}
                                """.formatted(localId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.numeroSerie").value("SN123"))
                .andExpect(jsonPath("$.local.id").value(localId));

        mockMvc.perform(get("/equipamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].nome").value("Projetor"))
                .andExpect(jsonPath("$[0].local.id").value(localId));
    }

    @Test
    void listasDevemComecarVazias() throws Exception {
        mockMvc.perform(get("/locais"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/equipamentos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
