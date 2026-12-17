package br.inatel.chamados.integracao;

import org.junit.jupiter.api.Test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Arquivos estáticos com hash do conteúdo na URL e cache longo, favicon público
 * e metadados das páginas (UI/UX e Lighthouse).
 */
class RecursosEstaticosIntegracaoTest extends IntegracaoTest {

    private String html(String caminho) throws Exception {
        return mockMvc.perform(get(caminho)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private static String encontrar(String html, String regex) {
        Matcher m = Pattern.compile(regex).matcher(html);
        assertTrue(m.find(), "não encontrado na página: " + regex);
        return m.group();
    }

    @Test
    void paginasReferenciamArquivosComHashDoConteudo() throws Exception {
        String pagina = html("/chamados");
        encontrar(pagina, "/css/app-[0-9a-f]{32}\\.css");
        encontrar(pagina, "/js/app-[0-9a-f]{32}\\.js");
        encontrar(pagina, "/js/chamados-[0-9a-f]{32}\\.js");
        encontrar(pagina, "/img/favicon-[0-9a-f]{32}\\.svg");
    }

    @Test
    void arquivoVersionadoEPublicoEComCacheDeUmAno() throws Exception {
        String css = encontrar(html("/"), "/css/app-[0-9a-f]{32}\\.css");

        mockMvc.perform(get(css))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=31536000")))
                .andExpect(header().string("Cache-Control", containsString("public")));
    }

    @Test
    void faviconVersionadoAbreSemLogin() throws Exception {
        String favicon = encontrar(html("/usuarios/login"), "/img/favicon-[0-9a-f]{32}\\.svg");

        mockMvc.perform(get(favicon))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/svg+xml"));
    }

    @Test
    void paginasHtmlNaoSaoGuardadasEmCache() throws Exception {
        mockMvc.perform(get("/chamados"))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    @Test
    void paginasTemDescricaoEIdioma() throws Exception {
        for (String caminho : new String[]{"/", "/chamados", "/usuarios/login"}) {
            String pagina = html(caminho);
            encontrar(pagina, "<html lang=\"pt-BR\"");
            encontrar(pagina, "<meta name=\"description\" content=\"[^\"]{40,}\"");
        }
    }

    @Test
    void robotsELlmsTxtSaoPublicosEEmTextoSimples() throws Exception {
        mockMvc.perform(get("/robots.txt"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().string(containsString("User-agent: *")))
                // a tela de login pode ser indexada; o resto de /usuarios/ não
                .andExpect(content().string(containsString("Allow: /usuarios/login")));
        // O charset=UTF-8 vem de server.mime-mappings, aplicado pelo Tomcat (não pelo MockMvc):
        // aqui conferimos que o arquivo está em UTF-8; o cabeçalho foi conferido com curl.
        String llms = mockMvc.perform(get("/llms.txt"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(llms.startsWith("# Sistema de Chamados de Manutenção"));
    }

    @Test
    void tabelaRolavelPodeSerFocadaPeloTeclado() throws Exception {
        encontrar(html("/chamados"), "class=\"tabela-rolavel\" tabindex=\"0\" role=\"region\" aria-label=\"[^\"]+\"");
    }
}
