package br.inatel.chamados.integracao;

import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.ChamadoRepository;
import br.inatel.chamados.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HistoricoFiltrosIntegracaoTest extends IntegracaoTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ChamadoRepository chamadoRepository;

    private Usuario tecnico;
    private Usuario outroTecnico;

    @BeforeEach
    void criarTecnicos() {
        tecnico = usuarioRepository.save(new Usuario(null, "Felipe", "felipe@teste.com", "hash", "TECNICO"));
        outroTecnico = usuarioRepository.save(new Usuario(null, "Ana", "ana@teste.com", "hash", "TECNICO"));
    }

    private Chamado chamado(String titulo, Prioridade prioridade, StatusChamado status, Usuario tecnicoAtribuido) {
        Chamado chamado = new Chamado(titulo, "Descrição", prioridade);
        chamado.setStatus(status);
        chamado.setDataAbertura(LocalDateTime.now());
        chamado.setTecnico(tecnicoAtribuido);
        return chamadoRepository.save(chamado);
    }

    private void mudarStatus(Long id, String status, Usuario quem) throws Exception {
        mockMvc.perform(patch("/api/chamados/" + id + "/status").with(logadoComo(quem)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"" + status + "\"}"))
                .andExpect(status().isOk());
    }

    // ---------- histórico ----------

    @Test
    void cadaMudancaDeStatusFicaNoHistoricoComOResponsavel() throws Exception {
        Chamado chamado = chamado("Projetor", Prioridade.ALTA, StatusChamado.ABERTO, null);

        mudarStatus(chamado.getId(), "EM_ANDAMENTO", tecnico);
        mudarStatus(chamado.getId(), "RESOLVIDO", tecnico);

        mockMvc.perform(get("/api/chamados/" + chamado.getId() + "/historico"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].statusAnterior").value("ABERTO"))
                .andExpect(jsonPath("$[0].statusNovo").value("EM_ANDAMENTO"))
                .andExpect(jsonPath("$[0].responsavel").value("Felipe"))
                .andExpect(jsonPath("$[0].perfilResponsavel").value("TECNICO"))
                .andExpect(jsonPath("$[0].data", notNullValue()))
                .andExpect(jsonPath("$[1].statusAnterior").value("EM_ANDAMENTO"))
                .andExpect(jsonPath("$[1].statusNovo").value("RESOLVIDO"));
    }

    @Test
    void historicoNaoExpoeEmailNemDadosDoChamado() throws Exception {
        Chamado chamado = chamado("Projetor", Prioridade.ALTA, StatusChamado.ABERTO, null);
        mudarStatus(chamado.getId(), "EM_ANDAMENTO", tecnico);

        mockMvc.perform(get("/api/chamados/" + chamado.getId() + "/historico"))
                .andExpect(content().string(not(containsString("felipe@teste.com"))))
                .andExpect(content().string(not(containsString("senha"))))
                .andExpect(jsonPath("$[0].chamado").doesNotExist());
    }

    @Test
    void transicaoRecusadaNaoEntraNoHistorico() throws Exception {
        Chamado chamado = chamado("Projetor", Prioridade.ALTA, StatusChamado.ABERTO, tecnico);

        mockMvc.perform(patch("/api/chamados/" + chamado.getId() + "/status").with(logadoComo(tecnico)).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"FECHADO\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/chamados/" + chamado.getId() + "/historico"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void historicoDeChamadoSemAlteracoesEVazio() throws Exception {
        Chamado chamado = chamado("Projetor", Prioridade.ALTA, StatusChamado.ABERTO, null);

        mockMvc.perform(get("/api/chamados/" + chamado.getId() + "/historico"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void historicoDeChamadoInexistenteDa404() throws Exception {
        mockMvc.perform(get("/api/chamados/9999/historico"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Chamado não encontrado com id: 9999"));
    }

    @Test
    void historicoEPublico() throws Exception {
        Chamado chamado = chamado("Projetor", Prioridade.ALTA, StatusChamado.ABERTO, null);

        mockMvc.perform(get("/api/chamados/" + chamado.getId() + "/historico")).andExpect(status().isOk());
    }

    // ---------- filtros ----------

    private void criarMassaParaFiltros() {
        chamado("Projetor", Prioridade.ALTA, StatusChamado.ABERTO, null);
        chamado("Rede", Prioridade.ALTA, StatusChamado.EM_ANDAMENTO, tecnico);
        chamado("Impressora", Prioridade.BAIXA, StatusChamado.EM_ANDAMENTO, outroTecnico);
        chamado("Cadeira", Prioridade.MEDIA, StatusChamado.FECHADO, tecnico);
    }

    @Test
    void semFiltrosListaTodos() throws Exception {
        criarMassaParaFiltros();

        mockMvc.perform(get("/api/chamados"))
                .andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    void filtraPorStatus() throws Exception {
        criarMassaParaFiltros();

        mockMvc.perform(get("/api/chamados").param("status", "EM_ANDAMENTO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].titulo", containsInAnyOrder("Rede", "Impressora")));
    }

    @Test
    void filtraPorPrioridade() throws Exception {
        criarMassaParaFiltros();

        mockMvc.perform(get("/api/chamados").param("prioridade", "ALTA"))
                .andExpect(jsonPath("$[*].titulo", containsInAnyOrder("Projetor", "Rede")));
    }

    @Test
    void filtraPorTecnico() throws Exception {
        criarMassaParaFiltros();

        mockMvc.perform(get("/api/chamados").param("tecnicoId", tecnico.getId().toString()))
                .andExpect(jsonPath("$[*].titulo", containsInAnyOrder("Rede", "Cadeira")));
    }

    @Test
    void combinaFiltros() throws Exception {
        criarMassaParaFiltros();

        mockMvc.perform(get("/api/chamados")
                        .param("status", "EM_ANDAMENTO")
                        .param("tecnicoId", tecnico.getId().toString()))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].titulo").value("Rede"));
    }

    @Test
    void filtroSemResultadoDevolveListaVazia() throws Exception {
        criarMassaParaFiltros();

        mockMvc.perform(get("/api/chamados").param("status", "RESOLVIDO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void valorDeFiltroInvalidoDa400ComMensagem() throws Exception {
        mockMvc.perform(get("/api/chamados").param("status", "CANCELADO"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Valor inválido para o parâmetro status: CANCELADO"));
        mockMvc.perform(get("/api/chamados").param("tecnicoId", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Valor inválido para o parâmetro tecnicoId: abc"));
    }
}
