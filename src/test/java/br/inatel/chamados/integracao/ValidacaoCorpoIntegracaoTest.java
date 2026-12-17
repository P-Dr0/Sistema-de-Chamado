package br.inatel.chamados.integracao;

import br.inatel.chamados.repository.ChamadoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** @Valid nos corpos de chamados e atendimento: mensagens em texto, 400 antes de chegar ao service. */
class ValidacaoCorpoIntegracaoTest extends IntegracaoTest {

    @Autowired
    private ChamadoRepository chamadoRepository;

    private ResultActions abrir(String json) throws Exception {
        return mockMvc.perform(post("/api/chamados").with(csrf()).with(comoSolicitante())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    @Test
    void variosCamposInvalidosVoltamJuntosNaOrdemDoFormulario() throws Exception {
        long antes = chamadoRepository.count();

        abrir("""
                {"descricao": "  "}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Título é obrigatório; Descrição é obrigatória; Prioridade é obrigatória"));

        assertEquals(antes, chamadoRepository.count());
    }

    @Test
    void tituloAcimaDoLimiteDaColuna() throws Exception {
        abrir("""
                {"titulo": "%s", "descricao": "Sem imagem", "prioridade": "ALTA"}
                """.formatted("x".repeat(256)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Título deve ter no máximo 255 caracteres"));
    }

    @Test
    void prioridadeForaDaListaInformaOsValoresAceitos() throws Exception {
        abrir("""
                {"titulo": "Projetor", "descricao": "Sem imagem", "prioridade": "URGENTE"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Valor inválido para o campo prioridade: URGENTE (aceitos: BAIXA, MEDIA, ALTA)"));
    }

    @Test
    void jsonMalformadoOuCorpoAusente() throws Exception {
        abrir("{\"titulo\": ")
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Corpo da requisição ausente ou em formato JSON inválido"));
        abrir("")
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Corpo da requisição ausente ou em formato JSON inválido"));
    }

    @Test
    void semLoginContinua401MesmoComCorpoInvalido() throws Exception {
        mockMvc.perform(post("/api/chamados").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void statusAusenteOuInvalidoNaMudancaDeStatus() throws Exception {
        mockMvc.perform(patch("/api/chamados/9999/status").with(csrf()).with(comoAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Novo status é obrigatório"));

        mockMvc.perform(patch("/api/chamados/9999/status").with(csrf()).with(comoAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"CANCELADO\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(
                        "Valor inválido para o campo status: CANCELADO (aceitos: ABERTO, EM_ANDAMENTO, RESOLVIDO, FECHADO)"));
    }

    @Test
    void atribuicaoSemTecnico() throws Exception {
        mockMvc.perform(patch("/api/chamados/9999/tecnico").with(csrf()).with(comoAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Técnico é obrigatório"));
    }

    @Test
    void tipoErradoEmCampoQueNaoEEnumCaiNaMensagemGeral() throws Exception {
        mockMvc.perform(patch("/api/chamados/9999/tecnico").with(csrf()).with(comoAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tecnicoId\": \"abc\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Corpo da requisição ausente ou em formato JSON inválido"));
    }

    @Test
    void documentacaoDaApiMostraAsRegras() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.schemas.AbrirChamadoRequest.required.length()").value(3))
                .andExpect(jsonPath("$.components.schemas.AbrirChamadoRequest.properties.titulo.maxLength").value(255))
                .andExpect(jsonPath("$.components.schemas.AbrirChamadoRequest.properties.descricao.maxLength").value(1000));
    }
}
