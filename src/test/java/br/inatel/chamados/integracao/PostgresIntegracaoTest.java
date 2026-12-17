package br.inatel.chamados.integracao;

import br.inatel.chamados.dto.AbrirChamadoRequest;
import br.inatel.chamados.dto.AbrirChamadoRequest.Referencia;
import br.inatel.chamados.model.Chamado;
import br.inatel.chamados.model.Equipamento;
import br.inatel.chamados.model.HistoricoChamado;
import br.inatel.chamados.model.Local;
import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import br.inatel.chamados.model.Usuario;
import br.inatel.chamados.repository.ChamadoRepository;
import br.inatel.chamados.repository.EquipamentoRepository;
import br.inatel.chamados.repository.LocalRepository;
import br.inatel.chamados.repository.UsuarioRepository;
import br.inatel.chamados.service.AberturaChamadoService;
import br.inatel.chamados.service.AtendimentoService;
import br.inatel.chamados.service.HistoricoChamadoService;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Roda as migrações do Flyway e o fluxo principal num PostgreSQL de verdade
 * (binário embutido, sem Docker), com a mesma validação de esquema da produção.
 * Os demais testes usam o H2 em modo PostgreSQL.
 */
@SpringBootTest(properties = {
        "app.admin.email=admin@teste.com",
        "app.admin.password=SenhaAdmin#2026"
})
@DirtiesContext
@Transactional
class PostgresIntegracaoTest {

    private static final EmbeddedPostgres POSTGRES = iniciar();

    private static EmbeddedPostgres iniciar() {
        try {
            return EmbeddedPostgres.builder().start();
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível iniciar o PostgreSQL embutido", e);
        }
    }

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registro) {
        registro.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registro.add("spring.datasource.username", () -> "postgres");
        registro.add("spring.datasource.password", () -> "");
        registro.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @AfterAll
    static void parar() throws IOException {
        POSTGRES.close();
    }

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private LocalRepository localRepository;
    @Autowired
    private EquipamentoRepository equipamentoRepository;
    @Autowired
    private ChamadoRepository chamadoRepository;
    @Autowired
    private AberturaChamadoService aberturaService;
    @Autowired
    private AtendimentoService atendimentoService;
    @Autowired
    private HistoricoChamadoService historicoService;

    @Test
    void flywayCriaOEsquemaNoPostgres() {
        String banco = jdbc.queryForObject("select version()", String.class);
        assertTrue(banco.startsWith("PostgreSQL"), banco);

        Integer migracoes = jdbc.queryForObject(
                "select count(*) from flyway_schema_history where success and version = '1'", Integer.class);
        assertEquals(1, migracoes);
    }

    @Test
    void contasIniciaisSaoCriadasNoBanco() {
        assertNotNull(usuarioRepository.findByEmail("admin@teste.com"));
        assertNotNull(usuarioRepository.findByEmail("visitante@chamados.com"));
    }

    @Test
    void fluxoCompletoDeAtendimentoFuncionaNoPostgres() {
        Usuario maria = usuarioRepository.save(new Usuario(null, "Maria", "maria@teste.com", "hash", "SOLICITANTE"));
        Usuario felipe = usuarioRepository.save(new Usuario(null, "Felipe", "felipe@teste.com", "hash", "TECNICO"));
        Local lab = localRepository.save(new Local("Laboratório 3"));
        Equipamento projetor = new Equipamento();
        projetor.setNome("Projetor");
        projetor.setNumeroSerie("EP-001");
        projetor.setLocal(lab);
        equipamentoRepository.save(projetor);

        Chamado chamado = aberturaService.abrir(new AbrirChamadoRequest("Projetor não liga", "x".repeat(1000),
                Prioridade.ALTA, null, new Referencia(projetor.getId())), maria.getId());
        atendimentoService.atualizarStatus(chamado.getId(), StatusChamado.EM_ANDAMENTO, felipe.getId());
        entityManager.flush();
        entityManager.clear();

        List<Chamado> emAndamento = chamadoRepository.filtrar(StatusChamado.EM_ANDAMENTO, Prioridade.ALTA, felipe.getId());
        assertEquals(1, emAndamento.size());
        assertEquals("Laboratório 3", emAndamento.get(0).getLocal().getNome());
        assertEquals("Felipe", emAndamento.get(0).getTecnico().getNome());
        assertEquals(1, chamadoRepository.filtrar(null, null, null).size());

        List<HistoricoChamado> historico = historicoService.listarPorChamado(chamado.getId());
        assertEquals(1, historico.size());
        assertEquals("Felipe", historico.get(0).getUsuario().getNome());
    }

    @Test
    void buscaDeLocalIgnoraMaiusculasNoPostgres() {
        localRepository.save(new Local("Laboratório 3"));

        assertTrue(localRepository.existsByNomeIgnoreCase("LABORATÓRIO 3"));
    }

    @Test
    void bancoRecusaStatusForaDaLista() {
        assertThrows(Exception.class, () -> jdbc.update(
                "insert into chamado (titulo, descricao, prioridade, status, data_abertura) "
                        + "values ('t', 'd', 'ALTA', 'INVENTADO', now())"));
    }
}
