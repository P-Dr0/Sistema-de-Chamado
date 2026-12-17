package br.inatel.chamados.integracao;

import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.ChamadoRepository;
import br.inatel.chamados.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/** Páginas separadas com menu lateral: quem acessa cada uma e o que cada perfil vê. */
class PaginasIntegracaoTest extends IntegracaoTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ChamadoRepository chamadoRepository;

    private Chamado salvarChamado(StatusChamado status) {
        Chamado chamado = new Chamado("Projetor sem imagem", "Não liga", Prioridade.MEDIA);
        chamado.setStatus(status);
        chamado.setDataAbertura(LocalDateTime.now());
        return chamadoRepository.save(chamado);
    }

    // ---------- acesso ----------

    @Test
    void paginasDeConsultaSaoPublicas() throws Exception {
        String[][] paginas = {
                {"/chamados", "chamados"}, {"/locais", "locais"}, {"/equipamentos", "equipamentos"}
        };
        for (String[] pagina : paginas) {
            mockMvc.perform(get(pagina[0]))
                    .andExpect(status().isOk())
                    .andExpect(view().name(pagina[1]))
                    // URL com o hash do conteúdo: /js/chamados-<md5>.js
                    .andExpect(content().string(matchesPattern("(?s).*/js/" + pagina[1] + "-[0-9a-f]{32}\\.js.*")));
        }
    }

    @Test
    void detalheDoChamadoEPublicoE404QuandoNaoExiste() throws Exception {
        Chamado chamado = salvarChamado(StatusChamado.ABERTO);

        mockMvc.perform(get("/chamados/" + chamado.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("chamado-detalhe"))
                .andExpect(content().string(containsString("data-chamado-id=\"" + chamado.getId() + "\"")));
        mockMvc.perform(get("/chamados/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void novoChamadoExigeLogin() throws Exception {
        mockMvc.perform(get("/chamados/novo"))
                .andExpect(redirectedUrl("/usuarios/login"));
        mockMvc.perform(get("/chamados/novo").with(comoSolicitante()))
                .andExpect(status().isOk())
                .andExpect(view().name("chamado-novo"))
                .andExpect(content().string(containsString("id=\"formNovoChamado\"")));
    }

    @Test
    void meusAtendimentosSaoSoDoTecnico() throws Exception {
        mockMvc.perform(get("/atendimentos")).andExpect(redirectedUrl("/usuarios/login"));
        mockMvc.perform(get("/atendimentos").with(comoSolicitante())).andExpect(status().isForbidden());
        mockMvc.perform(get("/atendimentos").with(comoTecnico()))
                .andExpect(status().isOk())
                .andExpect(view().name("atendimentos"));
    }

    @Test
    void apiSemLoginResponde401EmVezDeRedirecionar() throws Exception {
        mockMvc.perform(get("/api/chamados/atribuidos")).andExpect(status().isUnauthorized());
    }

    @Test
    void estilosEScriptsSaoPublicos() throws Exception {
        String[] arquivos = {"/css/app.css", "/js/app.js", "/js/chamados.js", "/js/chamado-novo.js",
                "/js/chamado-detalhe.js", "/js/atendimentos.js", "/js/locais.js", "/js/equipamentos.js"};
        for (String arquivo : arquivos) {
            mockMvc.perform(get(arquivo)).andExpect(status().isOk());
        }
    }

    // ---------- menu lateral por perfil ----------

    @Test
    void anonimoVeMenuDeConsultaEBotaoEntrar() throws Exception {
        mockMvc.perform(get("/chamados"))
                .andExpect(content().string(containsString("Você está apenas visualizando")))
                .andExpect(content().string(not(containsString(">Novo chamado</a>"))))
                .andExpect(content().string(not(containsString(">Meus atendimentos</a>"))))
                .andExpect(content().string(not(containsString("name=\"usuario-perfil\""))));
    }

    @Test
    void menuMarcaAPaginaAtual() throws Exception {
        mockMvc.perform(get("/locais"))
                .andExpect(content().string(containsString("href=\"/locais\" aria-current=\"page\"")));
    }

    @Test
    void tecnicoVeMeusAtendimentosEPerfilLegivel() throws Exception {
        Usuario tecnico = usuarioRepository.save(new Usuario(null, "Felipe", "felipe@teste.com", "hash", "TECNICO"));

        mockMvc.perform(get("/chamados").with(logadoComo(tecnico)))
                .andExpect(content().string(containsString(">Meus atendimentos</a>")))
                .andExpect(content().string(containsString(">Novo chamado</a>")))
                .andExpect(content().string(containsString("Técnico")))
                .andExpect(content().string(containsString("name=\"usuario-id\" content=\"" + tecnico.getId() + "\"")))
                .andExpect(content().string(containsString("Sair")));
    }

    // ---------- cadastros só para administrador ----------

    @Test
    void formulariosDeCadastroSoAparecemParaAdministrador() throws Exception {
        mockMvc.perform(get("/locais").with(comoSolicitante()))
                .andExpect(content().string(not(containsString("id=\"formLocal\""))));
        mockMvc.perform(get("/equipamentos").with(comoTecnico()))
                .andExpect(content().string(not(containsString("id=\"formEquipamento\""))));

        mockMvc.perform(get("/locais").with(comoAdmin()))
                .andExpect(content().string(containsString("id=\"formLocal\"")));
        mockMvc.perform(get("/equipamentos").with(comoAdmin()))
                .andExpect(content().string(containsString("id=\"formEquipamento\"")));
    }

    // ---------- início ----------

    @Test
    void inicioMostraNumerosComLinkParaListaFiltradaERecentes() throws Exception {
        Chamado chamado = salvarChamado(StatusChamado.EM_ANDAMENTO);

        mockMvc.perform(get("/"))
                .andExpect(content().string(containsString("href=\"/chamados?status=EM_ANDAMENTO\"")))
                .andExpect(content().string(containsString("href=\"/chamados/" + chamado.getId() + "\"")))
                .andExpect(content().string(containsString("etiqueta-EM_ANDAMENTO")))
                .andExpect(content().string(containsString("Em andamento")))
                .andExpect(content().string(containsString("Média")))
                .andExpect(content().string(containsString("Quer experimentar?")));
    }

    @Test
    void inicioSaudaUsuarioLogadoEOfereceNovoChamado() throws Exception {
        Usuario usuario = usuarioRepository.save(new Usuario(null, "Maria", "maria@teste.com", "hash", "SOLICITANTE"));

        mockMvc.perform(get("/").with(logadoComo(usuario)))
                .andExpect(content().string(containsString("Olá, Maria")))
                .andExpect(content().string(containsString("+ Novo chamado")))
                .andExpect(content().string(not(containsString("Quer experimentar?"))));
    }

    // ---------- técnicos para atribuição ----------

    @Test
    void administradorListaTecnicosSemEmail() throws Exception {
        usuarioRepository.save(new Usuario(null, "Zeca", "zeca@teste.com", "hash", "TECNICO"));
        usuarioRepository.save(new Usuario(null, "Ana", "ana@teste.com", "hash", "TECNICO"));
        usuarioRepository.save(new Usuario(null, "Maria", "maria@teste.com", "hash", "SOLICITANTE"));

        mockMvc.perform(get("/api/tecnicos").with(comoAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].nome").value("Ana"))
                .andExpect(jsonPath("$[1].nome").value("Zeca"))
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    void listaDeTecnicosESoParaAdministrador() throws Exception {
        mockMvc.perform(get("/api/tecnicos").with(comoTecnico())).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/tecnicos")).andExpect(status().isUnauthorized());
    }
}
