package br.inatel.chamados.integracao;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class UsuarioAcessoIntegracaoTest extends IntegracaoTest {

    private MockHttpSession login(String email, String senha) throws Exception {
        return (MockHttpSession) mockMvc.perform(post("/usuarios/login")
                        .param("email", email)
                        .param("senha", senha))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/dashboard"))
                .andReturn().getRequest().getSession();
    }

    private MockHttpSession sessaoComPerfil(String perfil) {
        MockHttpSession sessao = new MockHttpSession();
        sessao.setAttribute("usuarioId", 999L);
        sessao.setAttribute("usuarioNome", "Teste");
        sessao.setAttribute("usuarioPerfil", perfil);
        return sessao;
    }

    @Test
    void telaDeLoginDeveSerPublica() throws Exception {
        mockMvc.perform(get("/usuarios/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    void semLoginDeveRedirecionarParaATelaDeLogin() throws Exception {
        mockMvc.perform(get("/usuarios"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/login"));
        mockMvc.perform(get("/usuarios/novo"))
                .andExpect(redirectedUrl("/usuarios/login"));
    }

    @Test
    void administradorCriadoNaInicializacaoDeveConseguirEntrarEListarUsuarios() throws Exception {
        MockHttpSession sessao = login(ADMIN_EMAIL, ADMIN_SENHA);

        assertTrue("ADMIN".equals(sessao.getAttribute("usuarioPerfil")));
        mockMvc.perform(get("/usuarios").session(sessao))
                .andExpect(status().isOk())
                .andExpect(view().name("usuarios"))
                .andExpect(content().string(containsString(ADMIN_EMAIL)));
    }

    @Test
    void loginComSenhaErradaDeveMostrarErro() throws Exception {
        mockMvc.perform(post("/usuarios/login")
                        .param("email", ADMIN_EMAIL)
                        .param("senha", "senha-errada"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(model().attribute("erro", "E-mail ou senha inválidos."))
                .andExpect(request().sessionAttributeDoesNotExist("usuarioId"));
    }

    @Test
    void solicitanteETecnicoNaoPodemListarNemCadastrarUsuarios() throws Exception {
        for (String perfil : new String[]{"SOLICITANTE", "TECNICO"}) {
            MockHttpSession sessao = sessaoComPerfil(perfil);
            mockMvc.perform(get("/usuarios").session(sessao))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/usuarios/novo").session(sessao))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/usuarios").session(sessao)
                            .param("nome", "Invasor")
                            .param("email", "invasor@teste.com")
                            .param("senha", "123456")
                            .param("perfil", "ADMIN"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void administradorDeveCadastrarUsuarioQueConsegueEntrar() throws Exception {
        MockHttpSession admin = login(ADMIN_EMAIL, ADMIN_SENHA);

        mockMvc.perform(post("/usuarios").session(admin)
                        .param("nome", "Técnico Novo")
                        .param("email", "Tecnico@Teste.com")
                        .param("senha", "senha123")
                        .param("perfil", "TECNICO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"));

        MockHttpSession tecnico = login("tecnico@teste.com", "senha123");
        assertTrue("TECNICO".equals(tecnico.getAttribute("usuarioPerfil")));
    }

    @Test
    void cadastroComEmailDuplicadoDeveVoltarAoFormularioComErro() throws Exception {
        MockHttpSession admin = login(ADMIN_EMAIL, ADMIN_SENHA);

        mockMvc.perform(post("/usuarios").session(admin)
                        .param("nome", "Outro Admin")
                        .param("email", ADMIN_EMAIL)
                        .param("senha", "senha123")
                        .param("perfil", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(view().name("usuario-form"))
                .andExpect(model().attribute("erro", "E-mail já cadastrado."));
    }

    @Test
    void logoutDeveEncerrarASessao() throws Exception {
        MockHttpSession sessao = login(ADMIN_EMAIL, ADMIN_SENHA);

        mockMvc.perform(post("/usuarios/logout").session(sessao))
                .andExpect(redirectedUrl("/usuarios/login"));

        assertTrue(sessao.isInvalid());
    }
}
