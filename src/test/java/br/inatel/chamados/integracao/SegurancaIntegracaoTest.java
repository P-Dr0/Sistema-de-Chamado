package br.inatel.chamados.integracao;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Matriz de acesso: quem pode ver e quem pode alterar cada recurso. */
class SegurancaIntegracaoTest extends IntegracaoTest {

    private static final String CHAMADO = """
            {"titulo": "Projetor", "descricao": "Sem imagem", "prioridade": "ALTA"}
            """;

    @Test
    void dashboardEConsultasSaoPublicos() throws Exception {
        for (String rota : new String[]{"/", "/dashboard", "/api/chamados", "/api/locais", "/api/equipamentos"}) {
            mockMvc.perform(get(rota)).andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/chamados/9999")).andExpect(status().isNotFound());
    }

    @Test
    void abrirChamadoSemLoginRetorna401() throws Exception {
        mockMvc.perform(post("/api/chamados").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(CHAMADO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void cadastrosSemLoginRetornam401() throws Exception {
        mockMvc.perform(post("/api/locais").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nome\": \"Sala\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/equipamentos").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void qualquerPerfilLogadoPodeAbrirChamado() throws Exception {
        mockMvc.perform(post("/api/chamados").with(comoSolicitante()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(CHAMADO))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/chamados").with(comoTecnico()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(CHAMADO))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/chamados").with(comoAdmin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(CHAMADO))
                .andExpect(status().isCreated());
    }

    @Test
    void postSemTokenCsrfERecusadoMesmoLogado() throws Exception {
        mockMvc.perform(post("/api/chamados").with(comoSolicitante())
                        .contentType(MediaType.APPLICATION_JSON).content(CHAMADO))
                .andExpect(status().isForbidden());
    }

    @Test
    void solicitanteETecnicoNaoCadastramLocaisNemEquipamentos() throws Exception {
        for (var perfil : new org.springframework.test.web.servlet.request.RequestPostProcessor[]{
                comoSolicitante(), comoTecnico()}) {
            mockMvc.perform(post("/api/locais").with(perfil).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content("{\"nome\": \"Sala\"}"))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/equipamentos").with(perfil).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void administradorCadastraLocal() throws Exception {
        mockMvc.perform(post("/api/locais").with(comoAdmin()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nome\": \"Sala 1\"}"))
                .andExpect(status().isOk());
    }
}
