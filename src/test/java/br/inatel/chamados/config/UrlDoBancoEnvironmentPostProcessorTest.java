package br.inatel.chamados.config;

import br.inatel.chamados.config.UrlDoBancoEnvironmentPostProcessor.Conexao;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.*;

class UrlDoBancoEnvironmentPostProcessorTest {

    private final UrlDoBancoEnvironmentPostProcessor processador = new UrlDoBancoEnvironmentPostProcessor();

    @Test
    void converteUrlDoNeonComParametros() {
        Conexao conexao = UrlDoBancoEnvironmentPostProcessor.converter(
                "postgresql://dono:s3nh%40forte@ep-teste.sa-east-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require")
                .orElseThrow();

        assertEquals("jdbc:postgresql://ep-teste.sa-east-1.aws.neon.tech/neondb?sslmode=require&channelBinding=require",
                conexao.jdbcUrl());
        assertEquals("dono", conexao.usuario());
        assertEquals("s3nh@forte", conexao.senha());
    }

    @Test
    void mantemPortaEAceitaEsquemaPostgres() {
        Conexao conexao = UrlDoBancoEnvironmentPostProcessor.converter("postgres://u:p@localhost:5433/chamados")
                .orElseThrow();

        assertEquals("jdbc:postgresql://localhost:5433/chamados", conexao.jdbcUrl());
    }

    @Test
    void naoMexeEmUrlJdbcNemEmUrlAusente() {
        assertTrue(UrlDoBancoEnvironmentPostProcessor.converter("jdbc:postgresql://localhost/chamados").isEmpty());
        assertTrue(UrlDoBancoEnvironmentPostProcessor.converter(null).isEmpty());
        assertTrue(UrlDoBancoEnvironmentPostProcessor.converter(" ").isEmpty());
    }

    @Test
    void recusaUrlSemServidor() {
        assertThrows(IllegalStateException.class,
                () -> UrlDoBancoEnvironmentPostProcessor.converter("postgresql:///banco"));
    }

    @Test
    void preencheAsPropriedadesDoSpringComOsDadosDaUrl() {
        MockEnvironment ambiente = new MockEnvironment()
                .withProperty("DATABASE_URL", "postgresql://dono:segredo@servidor/neondb?sslmode=require");

        processador.postProcessEnvironment(ambiente, new SpringApplication());

        assertEquals("jdbc:postgresql://servidor/neondb?sslmode=require", ambiente.getProperty("spring.datasource.url"));
        assertEquals("dono", ambiente.getProperty("spring.datasource.username"));
        assertEquals("segredo", ambiente.getProperty("spring.datasource.password"));
    }

    @Test
    void usuarioESenhaSeparadosTemPrioridade() {
        MockEnvironment ambiente = new MockEnvironment()
                .withProperty("DATABASE_URL", "postgresql://dono:segredo@servidor/neondb")
                .withProperty("DATABASE_USERNAME", "outro")
                .withProperty("DATABASE_PASSWORD", "outraSenha");

        processador.postProcessEnvironment(ambiente, new SpringApplication());

        assertEquals("outro", ambiente.getProperty("spring.datasource.username"));
        assertEquals("outraSenha", ambiente.getProperty("spring.datasource.password"));
    }

    @Test
    void semDatabaseUrlNaoAlteraNada() {
        MockEnvironment ambiente = new MockEnvironment();

        processador.postProcessEnvironment(ambiente, new SpringApplication());

        assertNull(ambiente.getProperty("spring.datasource.url"));
    }
}
