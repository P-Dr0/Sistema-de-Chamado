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
        mockMvc.perform(get("/h2-console"))
                .andExpect(status().isNotFound());
    }
}
