package br.inatel.chamados.integracao;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

class UsuarioAcessoIntegracaoTest extends IntegracaoTest {

    private static final String VISITANTE_EMAIL = "visitante@chamados.com";
    private static final String VISITANTE_SENHA = "visitante";

    private MockHttpSession login(String email, String senha) throws Exception {
        return (MockHttpSession) mockMvc.perform(formLogin("/usuarios/login")
                        .userParameter("email")
                        .passwordParam("senha")
                        .user(email)
                        .password(senha))
                .andExpect(authenticated())
                .andExpect(redirectedUrl("/"))
                .andReturn().getRequest().getSession();
    }

    @Test
    void telaDeLoginDeveSerPublicaETrazerOBotaoDeVisitante() throws Exception {
        mockMvc.perform(get("/usuarios/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(content().string(containsString("Entrar como visitante")))
                .andExpect(content().string(containsString("value=\"" + VISITANTE_EMAIL + "\"")));
    }

    @Test
    void semLoginAsPaginasDeUsuariosRedirecionamParaOLogin() throws Exception {
        mockMvc.perform(get("/usuarios"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios/login"));
        mockMvc.perform(get("/usuarios/novo"))
                .andExpect(redirectedUrl("/usuarios/login"));
    }

    @Test
    void administradorCriadoNaInicializacaoDeveConseguirEntrarEListarUsuarios() throws Exception {
        mockMvc.perform(formLogin("/usuarios/login").userParameter("email").passwordParam("senha")
                        .user(ADMIN_EMAIL).password(ADMIN_SENHA))
                .andExpect(authenticated().withUsername(ADMIN_EMAIL).withRoles("ADMIN"));

        MockHttpSession sessao = login(ADMIN_EMAIL, ADMIN_SENHA);
        mockMvc.perform(get("/usuarios").session(sessao))
                .andExpect(status().isOk())
                .andExpect(view().name("usuarios"))
                .andExpect(content().string(containsString(ADMIN_EMAIL)));
    }

    @Test
    void emailDoLoginNaoDiferenciaMaiusculas() throws Exception {
        login("  Admin@Teste.com ", ADMIN_SENHA);
    }

    @Test
    void loginComSenhaErradaDeveVoltarParaATelaComErro() throws Exception {
        mockMvc.perform(formLogin("/usuarios/login").userParameter("email").passwordParam("senha")
                        .user(ADMIN_EMAIL).password("senha-errada"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/usuarios/login?erro"));

        mockMvc.perform(get("/usuarios/login").param("erro", ""))
                .andExpect(model().attribute("erro", "E-mail ou senha inválidos."));
    }

    @Test
    void loginSemTokenCsrfDeveSerRecusado() throws Exception {
        mockMvc.perform(post("/usuarios/login")
                        .param("email", ADMIN_EMAIL)
                        .param("senha", ADMIN_SENHA))
                .andExpect(status().isForbidden())
                .andExpect(unauthenticated());
    }

    @Test
    void loginDeveTrocarOIdDaSessao() throws Exception {
        MockHttpSession sessaoAnterior = new MockHttpSession();
        String idAnterior = sessaoAnterior.getId();

        // O navegador informa a sessão atual pelo cookie; desde o Spring Security 7.2 a troca
        // de ID só acontece quando a requisição traz esse ID (requestedSessionId).
        MockHttpSession sessaoNova = (MockHttpSession) mockMvc.perform(post("/usuarios/login")
                        .session(sessaoAnterior)
                        .with(requisicao -> {
                            requisicao.setRequestedSessionId(idAnterior);
                            requisicao.setRequestedSessionIdFromCookie(true);
                            return requisicao;
                        })
                        .with(csrf())
                        .param("email", ADMIN_EMAIL)
                        .param("senha", ADMIN_SENHA))
                .andExpect(authenticated())
                .andReturn().getRequest().getSession();

        assertNotEquals(idAnterior, sessaoNova.getId());
    }

    @Test
    void visitanteEntraComPerfilSolicitanteEPodeAbrirChamado() throws Exception {
        mockMvc.perform(formLogin("/usuarios/login").userParameter("email").passwordParam("senha")
                        .user(VISITANTE_EMAIL).password(VISITANTE_SENHA))
                .andExpect(authenticated().withRoles("SOLICITANTE"));

        MockHttpSession visitante = login(VISITANTE_EMAIL, VISITANTE_SENHA);
        mockMvc.perform(post("/api/chamados").session(visitante).with(csrf())
                        .contentType("application/json")
                        .content("""
                                {"titulo": "Teste do visitante", "descricao": "Funciona", "prioridade": "BAIXA"}
                                """))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/usuarios").session(visitante))
                .andExpect(status().isForbidden());
    }

    @Test
    void solicitanteETecnicoNaoPodemListarNemCadastrarUsuarios() throws Exception {
        for (var perfil : new org.springframework.test.web.servlet.request.RequestPostProcessor[]{
                comoSolicitante(), comoTecnico()}) {
            mockMvc.perform(get("/usuarios").with(perfil))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/usuarios/novo").with(perfil))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/usuarios").with(perfil).with(csrf())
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

        mockMvc.perform(post("/usuarios").session(admin).with(csrf())
                        .param("nome", "Técnico Novo")
                        .param("email", "Tecnico.Novo@Teste.com")
                        .param("senha", "senha123")
                        .param("perfil", "TECNICO"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/usuarios"));

        mockMvc.perform(formLogin("/usuarios/login").userParameter("email").passwordParam("senha")
                        .user("tecnico.novo@teste.com").password("senha123"))
                .andExpect(authenticated().withRoles("TECNICO"));
    }

    @Test
    void cadastroComEmailDuplicadoDeveVoltarAoFormularioComErro() throws Exception {
        mockMvc.perform(post("/usuarios").with(comoAdmin()).with(csrf())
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

        mockMvc.perform(post("/usuarios/logout").session(sessao).with(csrf()))
                .andExpect(redirectedUrl("/usuarios/login?saiu"))
                .andExpect(unauthenticated());

        mockMvc.perform(get("/usuarios/login").param("saiu", ""))
                .andExpect(model().attribute("mensagem", "Você saiu do sistema."));
    }
}
