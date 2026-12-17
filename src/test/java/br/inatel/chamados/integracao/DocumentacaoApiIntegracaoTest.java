package br.inatel.chamados.integracao;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** OpenAPI e Swagger UI públicos, só com a API, e o fluxo de token CSRF usado no Swagger UI. */
class DocumentacaoApiIntegracaoTest extends IntegracaoTest {

    @Test
    void especificacaoOpenApiEPublicaEDescreveSoAApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Sistema de Chamados de Manutenção"))
                .andExpect(jsonPath("$.paths['/api/chamados'].post").exists())
                .andExpect(jsonPath("$.paths['/api/chamados/{id}/status'].patch").exists())
                .andExpect(jsonPath("$.paths['/api/chamados/{id}/historico'].get").exists())
                .andExpect(jsonPath("$.paths['/api/locais']").exists())
                .andExpect(jsonPath("$.paths['/api/tecnicos']").exists())
                .andExpect(jsonPath("$.paths['/api/csrf']").exists())
                .andExpect(jsonPath("$.paths['/chamados']").doesNotExist())
                .andExpect(jsonPath("$.paths['/usuarios']").doesNotExist())
                .andExpect(jsonPath("$.components.securitySchemes.csrf.name").value("X-CSRF-TOKEN"));
    }

    @Test
    void escritasDeclaramLoginECsrfEConsultasNao() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.paths['/api/chamados'].post.security").exists())
                .andExpect(jsonPath("$.paths['/api/chamados'].get.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/chamados'].post.summary")
                        .value("Abre um chamado em nome do usuário logado"));
    }

    @Test
    void swaggerUiEPublico() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Swagger UI")));
        mockMvc.perform(get("/v3/api-docs/swagger-config"))
                .andExpect(status().isOk());
    }

    @Test
    void tokenDoEndpointCsrfPermiteEscreverNaMesmaSessao() throws Exception {
        MockHttpSession sessao = (MockHttpSession) mockMvc.perform(
                        formLogin("/usuarios/login").user("email", "visitante@chamados.com").password("senha", "visitante"))
                .andReturn().getRequest().getSession();

        String resposta = mockMvc.perform(get("/api/csrf").session(sessao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(resposta, "$.token");

        mockMvc.perform(post("/api/chamados").session(sessao)
                        .header("X-CSRF-TOKEN", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": "Pelo Swagger", "descricao": "Teste", "prioridade": "BAIXA"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.solicitante.nome").value("Visitante"));
    }

    @Test
    void escritaSemTokenCsrfContinuaRecusada() throws Exception {
        MockHttpSession sessao = (MockHttpSession) mockMvc.perform(
                        formLogin("/usuarios/login").user("email", "visitante@chamados.com").password("senha", "visitante"))
                .andReturn().getRequest().getSession();

        mockMvc.perform(post("/api/chamados").session(sessao)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": "Sem token", "descricao": "Teste", "prioridade": "BAIXA"}
                                """))
                .andExpect(status().isForbidden());
    }
}
