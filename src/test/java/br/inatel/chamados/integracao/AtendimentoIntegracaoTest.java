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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AtendimentoIntegracaoTest extends IntegracaoTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ChamadoRepository chamadoRepository;

    private Usuario admin;
    private Usuario tecnico;
    private Usuario outroTecnico;
    private Usuario solicitante;

    @BeforeEach
    void criarUsuarios() {
        admin = usuarioRepository.findByEmail(ADMIN_EMAIL);
        tecnico = usuarioRepository.save(new Usuario(null, "Felipe", "felipe@teste.com", "hash", "TECNICO"));
        outroTecnico = usuarioRepository.save(new Usuario(null, "Ana", "ana@teste.com", "hash", "TECNICO"));
        solicitante = usuarioRepository.save(new Usuario(null, "Maria", "maria@teste.com", "hash", "SOLICITANTE"));
    }

    private Chamado chamadoAberto(String titulo) {
        Chamado chamado = new Chamado(titulo, "Descrição", Prioridade.MEDIA);
        chamado.setStatus(StatusChamado.ABERTO);
        chamado.setDataAbertura(LocalDateTime.now());
        return chamadoRepository.save(chamado);
    }

    private ResultActions atribuir(Long chamadoId, Object tecnicoId, RequestPostProcessor quem) throws Exception {
        return mockMvc.perform(patch("/api/chamados/" + chamadoId + "/tecnico").with(quem).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tecnicoId\": " + tecnicoId + "}"));
    }

    private ResultActions mudarStatus(Long chamadoId, String status, RequestPostProcessor quem) throws Exception {
        return mockMvc.perform(patch("/api/chamados/" + chamadoId + "/status").with(quem).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\": \"" + status + "\"}"));
    }

    @Test
    void fluxoCompletoDoAtendimento() throws Exception {
        Chamado chamado = chamadoAberto("Projetor não liga");

        atribuir(chamado.getId(), tecnico.getId(), logadoComo(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tecnico.id").value(tecnico.getId()))
                .andExpect(jsonPath("$.tecnico.senha").doesNotExist());

        mockMvc.perform(get("/api/chamados/atribuidos").with(logadoComo(tecnico)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].titulo").value("Projetor não liga"));

        mudarStatus(chamado.getId(), "EM_ANDAMENTO", logadoComo(tecnico))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));
        mudarStatus(chamado.getId(), "RESOLVIDO", logadoComo(tecnico))
                .andExpect(jsonPath("$.status").value("RESOLVIDO"));
        mudarStatus(chamado.getId(), "FECHADO", logadoComo(tecnico))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FECHADO"));
    }

    @Test
    void tecnicoAssumeOChamadoAoIniciarOAtendimento() throws Exception {
        Chamado chamado = chamadoAberto("Sem internet");

        mudarStatus(chamado.getId(), "EM_ANDAMENTO", logadoComo(tecnico))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tecnico.id").value(tecnico.getId()))
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));

        mockMvc.perform(get("/api/chamados/atribuidos").with(logadoComo(tecnico)))
                .andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/chamados/atribuidos").with(logadoComo(outroTecnico)))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void tecnicoNaoAlteraChamadoDeOutroTecnico() throws Exception {
        Chamado chamado = chamadoAberto("Impressora");
        atribuir(chamado.getId(), outroTecnico.getId(), logadoComo(admin)).andExpect(status().isOk());

        mudarStatus(chamado.getId(), "EM_ANDAMENTO", logadoComo(tecnico))
                .andExpect(status().isForbidden())
                .andExpect(content().string("Este chamado está atribuído a outro técnico."));
    }

    @Test
    void naoPermitePularEtapasDoFluxo() throws Exception {
        Chamado chamado = chamadoAberto("Ar-condicionado");
        atribuir(chamado.getId(), tecnico.getId(), logadoComo(admin));

        mudarStatus(chamado.getId(), "RESOLVIDO", logadoComo(tecnico))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Transição de status não permitida: ABERTO → RESOLVIDO"));
    }

    @Test
    void administradorNaoIniciaAtendimentoSemTecnico() throws Exception {
        Chamado chamado = chamadoAberto("Cadeira quebrada");

        mudarStatus(chamado.getId(), "EM_ANDAMENTO", logadoComo(admin))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Atribua um técnico antes de iniciar o atendimento"));
    }

    @Test
    void administradorAvancaChamadoComTecnico() throws Exception {
        Chamado chamado = chamadoAberto("Monitor");
        atribuir(chamado.getId(), tecnico.getId(), logadoComo(admin));

        mudarStatus(chamado.getId(), "EM_ANDAMENTO", logadoComo(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));
    }

    @Test
    void naoAtribuiUsuarioQueNaoETecnico() throws Exception {
        Chamado chamado = chamadoAberto("Teclado");

        atribuir(chamado.getId(), solicitante.getId(), logadoComo(admin))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("O usuário selecionado não possui perfil de técnico"));
    }

    @Test
    void naoAtribuiTecnicoInexistenteNemSemInformarOTecnico() throws Exception {
        Chamado chamado = chamadoAberto("Mouse");

        atribuir(chamado.getId(), 9999, logadoComo(admin))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Técnico não encontrado com id: 9999"));
        atribuir(chamado.getId(), null, logadoComo(admin))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Técnico é obrigatório"));
    }

    @Test
    void naoReatribuiChamadoFechado() throws Exception {
        Chamado chamado = chamadoAberto("Lâmpada");
        chamado.setStatus(StatusChamado.FECHADO);

        atribuir(chamado.getId(), tecnico.getId(), logadoComo(admin))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Não é possível atribuir técnico a um chamado FECHADO"));
    }

    @Test
    void chamadoInexistenteDa404() throws Exception {
        mudarStatus(9999L, "EM_ANDAMENTO", logadoComo(tecnico))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Chamado não encontrado com id: 9999"));
        atribuir(9999L, tecnico.getId(), logadoComo(admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void statusInexistenteDa400() throws Exception {
        Chamado chamado = chamadoAberto("Projetor");

        mudarStatus(chamado.getId(), "CANCELADO", logadoComo(tecnico))
                .andExpect(status().isBadRequest());
    }

    // ---------- matriz de acesso ----------

    @Test
    void semLoginRecebe401() throws Exception {
        Chamado chamado = chamadoAberto("Projetor");

        mockMvc.perform(get("/api/chamados/atribuidos")).andExpect(status().isUnauthorized());
        mockMvc.perform(patch("/api/chamados/" + chamado.getId() + "/status").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"EM_ANDAMENTO\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void solicitanteNaoMexeNoAtendimento() throws Exception {
        Chamado chamado = chamadoAberto("Projetor");

        mudarStatus(chamado.getId(), "EM_ANDAMENTO", logadoComo(solicitante)).andExpect(status().isForbidden());
        atribuir(chamado.getId(), tecnico.getId(), logadoComo(solicitante)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/chamados/atribuidos").with(logadoComo(solicitante)))
                .andExpect(status().isForbidden());
    }

    @Test
    void somenteAdministradorAtribuiTecnico() throws Exception {
        Chamado chamado = chamadoAberto("Projetor");

        atribuir(chamado.getId(), tecnico.getId(), logadoComo(tecnico)).andExpect(status().isForbidden());
    }

    @Test
    void listaDeAtribuidosESoParaTecnico() throws Exception {
        mockMvc.perform(get("/api/chamados/atribuidos").with(logadoComo(admin)))
                .andExpect(status().isForbidden());
    }

    @Test
    void consultaPorIdContinuaPublica() throws Exception {
        Chamado chamado = chamadoAberto("Projetor");

        mockMvc.perform(get("/api/chamados/" + chamado.getId())).andExpect(status().isOk());
    }
}
