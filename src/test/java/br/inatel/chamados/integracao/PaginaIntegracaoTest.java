package br.inatel.chamados.integracao;

import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class PaginaIntegracaoTest extends IntegracaoTest {

    @Test
    void dashboardDeveRenderizarNaRaizENaRotaDashboard() throws Exception {
        for (String rota : new String[]{"/", "/dashboard"}) {
            mockMvc.perform(get(rota))
                    .andExpect(status().isOk())
                    .andExpect(view().name("dashboard"))
                    .andExpect(content().string(containsString("Sistema de Chamados de Manutenção")));
        }
    }

    @Test
    void consoleDoH2NaoDeveEstarDisponivelPorPadrao() throws Exception {
        mockMvc.perform(get("/h2-console").with(comoAdmin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void dashboardDeveTrazerOTokenCsrfParaOsPostsDoJavaScript() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("name=\"_csrf_header\"")));
    }

    @Test
    void visitanteAnonimoVeLinkDeEntrar() throws Exception {
        mockMvc.perform(get("/dashboard"))
                .andExpect(content().string(containsString("Entrar")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Sair"))));
    }

    @Test
    void usuarioLogadoVeNomePerfilEBotaoDeSair() throws Exception {
        mockMvc.perform(get("/dashboard").with(comoSolicitante()))
                .andExpect(content().string(containsString("solicitante@teste.com")))
                .andExpect(content().string(containsString("SOLICITANTE")))
                .andExpect(content().string(containsString("Sair")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString(">Usuários</a>"))));
    }

    @Test
    void administradorVeLinkParaUsuarios() throws Exception {
        mockMvc.perform(get("/dashboard").with(comoAdmin()))
                .andExpect(content().string(containsString(">Usuários</a>")));
    }
}
