package br.inatel.chamados.integracao;

import br.inatel.chamados.model.Local;
import com.jayway.jsonpath.JsonPath;
import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.LocalRepository;
import br.inatel.chamados.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChamadoIntegracaoTest extends IntegracaoTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private LocalRepository localRepository;

    @Autowired
    private EntityManager entityManager;

    /** Grava e limpa o cache do JPA, como acontece entre duas requisições reais. */
    private void novaRequisicao() {
        entityManager.flush();
        entityManager.clear();
    }

    private MvcResult abrir(String json) throws Exception {
        return mockMvc.perform(post("/api/chamados").with(csrf()).with(comoSolicitante())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andReturn();
    }

    @Test
    void deveAbrirChamadoComStatusAbertoEDataDeAbertura() throws Exception {
        mockMvc.perform(post("/api/chamados").with(csrf()).with(comoSolicitante())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": "Projetor não liga", "descricao": "Sem imagem", "prioridade": "ALTA"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.titulo").value("Projetor não liga"))
                .andExpect(jsonPath("$.prioridade").value("ALTA"))
                .andExpect(jsonPath("$.status").value("ABERTO"))
                .andExpect(jsonPath("$.dataAbertura", notNullValue()));
    }

    @Test
    void deveConsultarChamadoAbertoPeloId() throws Exception {
        String resposta = abrir("""
                {"titulo": "Ar-condicionado pingando", "descricao": "Sala 12", "prioridade": "MEDIA"}
                """).getResponse().getContentAsString();
        Number id = JsonPath.read(resposta, "$.id");

        mockMvc.perform(get("/api/chamados/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Ar-condicionado pingando"))
                .andExpect(jsonPath("$.status").value("ABERTO"));
    }

    @Test
    void deveListarChamadosAbertos() throws Exception {
        abrir("""
                {"titulo": "Impressora", "descricao": "Atolando papel", "prioridade": "BAIXA"}
                """);
        abrir("""
                {"titulo": "Rede", "descricao": "Sem internet no lab 3", "prioridade": "ALTA"}
                """);

        mockMvc.perform(get("/api/chamados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].titulo").value("Impressora"))
                .andExpect(jsonPath("$[1].titulo").value("Rede"));
    }

    @Test
    void deveRetornar400QuandoTituloEmBranco() throws Exception {
        mockMvc.perform(post("/api/chamados").with(csrf()).with(comoSolicitante())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": "  ", "descricao": "Sem imagem", "prioridade": "ALTA"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Título é obrigatório"));
    }

    @Test
    void deveRetornar400QuandoDescricaoAusente() throws Exception {
        mockMvc.perform(post("/api/chamados").with(csrf()).with(comoSolicitante())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": "Projetor", "prioridade": "ALTA"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Descrição é obrigatória"));
    }

    @Test
    void deveRetornar400QuandoPrioridadeAusente() throws Exception {
        mockMvc.perform(post("/api/chamados").with(csrf()).with(comoSolicitante())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": "Projetor", "descricao": "Sem imagem"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Prioridade é obrigatória"));
    }

    @Test
    void deveRetornar400QuandoPrioridadeInvalida() throws Exception {
        mockMvc.perform(post("/api/chamados").with(csrf()).with(comoSolicitante())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": "Projetor", "descricao": "Sem imagem", "prioridade": "URGENTE"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRetornar400QuandoLocalNaoExiste() throws Exception {
        mockMvc.perform(post("/api/chamados").with(csrf()).with(comoSolicitante())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": "Projetor", "descricao": "Sem imagem", "prioridade": "ALTA",
                                 "local": {"id": 9999}}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(containsString("Dados inválidos")));
    }

    @Test
    void deveVincularChamadoAoLocalExistente() throws Exception {
        Local local = localRepository.save(new Local("Laboratório 3"));

        mockMvc.perform(post("/api/chamados").with(csrf()).with(comoSolicitante())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": "Projetor", "descricao": "Sem imagem", "prioridade": "ALTA",
                                 "local": {"id": %d}}
                                """.formatted(local.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.local.id").value(local.getId()));
    }

    @Test
    void deveRetornar404QuandoChamadoNaoExiste() throws Exception {
        mockMvc.perform(get("/api/chamados/9999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Chamado não encontrado com id: 9999"));
    }

    @Test
    void naoDeveExporSenhaDoSolicitanteNoJson() throws Exception {
        Usuario solicitante = usuarioRepository.save(
                new Usuario(null, "Maria", "maria@teste.com", "$2a$10$hashQueNaoPodeVazar", "SOLICITANTE"));

        String criado = mockMvc.perform(post("/api/chamados").with(csrf()).with(comoSolicitante())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": "Projetor", "descricao": "Sem imagem", "prioridade": "ALTA",
                                 "solicitante": {"id": %d}}
                                """.formatted(solicitante.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.solicitante.id").value(solicitante.getId()))
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(criado, "$.id");
        novaRequisicao();

        mockMvc.perform(get("/api/chamados/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solicitante.email").value("maria@teste.com"))
                .andExpect(jsonPath("$.solicitante.senha").doesNotExist());

        String lista = mockMvc.perform(get("/api/chamados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].solicitante.nome").value("Maria"))
                .andReturn().getResponse().getContentAsString();

        assertFalse(lista.contains("hashQueNaoPodeVazar"));
        assertFalse(lista.contains("senha"));
    }

    @Test
    void respostaDoPostTrazApenasOIdDosVinculos() throws Exception {
        // Comportamento atual: o POST devolve o objeto recebido, então o solicitante
        // vem só com o id. Os dados completos aparecem nas consultas (GET).
        Usuario solicitante = usuarioRepository.save(
                new Usuario(null, "Maria", "maria@teste.com", "$2a$10$hash", "SOLICITANTE"));

        mockMvc.perform(post("/api/chamados").with(csrf()).with(comoSolicitante())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"titulo": "Projetor", "descricao": "Sem imagem", "prioridade": "ALTA",
                                 "solicitante": {"id": %d}}
                                """.formatted(solicitante.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.solicitante.id").value(solicitante.getId()))
                .andExpect(jsonPath("$.solicitante.email").doesNotExist());
    }
}
