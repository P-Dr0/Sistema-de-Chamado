package br.inatel.chamados.config;

import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Aceita DATABASE_URL no formato que Neon, Render e outros provedores entregam
 * (postgresql://usuario:senha@servidor/banco?sslmode=require) e o converte para as
 * propriedades JDBC do Spring. Assim basta colar a URL do provedor numa única variável.
 *
 * <p>Uma URL que já começa com "jdbc:" fica como está, com DATABASE_USERNAME e
 * DATABASE_PASSWORD (application-prod.properties). Usuário e senha separados, quando
 * informados, têm prioridade sobre os da URL.</p>
 */
public class UrlDoBancoEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    static final String VARIAVEL = "DATABASE_URL";
    private static final String FONTE = "urlDoBancoConvertida";

    /** Dados de conexão no formato do Spring. */
    record Conexao(String jdbcUrl, String usuario, String senha) {
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment ambiente, SpringApplication aplicacao) {
        converter(ambiente.getProperty(VARIAVEL)).ifPresent(conexao -> {
            Map<String, Object> propriedades = new HashMap<>();
            propriedades.put("spring.datasource.url", conexao.jdbcUrl());
            propriedades.put("spring.datasource.driver-class-name", "org.postgresql.Driver");
            String usuario = ambiente.getProperty("DATABASE_USERNAME");
            String senha = ambiente.getProperty("DATABASE_PASSWORD");
            propriedades.put("spring.datasource.username",
                    usuario == null || usuario.isBlank() ? conexao.usuario() : usuario);
            propriedades.put("spring.datasource.password",
                    senha == null || senha.isBlank() ? conexao.senha() : senha);
            ambiente.getPropertySources().addFirst(new MapPropertySource(FONTE, propriedades));
        });
    }

    /**
     * Converte postgres://usuario:senha@servidor[:porta]/banco?parametros.
     * Devolve vazio para URLs ausentes ou que já estão no formato JDBC.
     */
    static Optional<Conexao> converter(String url) {
        if (url == null || url.isBlank()) {
            return Optional.empty();
        }
        String texto = url.trim();
        if (!texto.startsWith("postgres://") && !texto.startsWith("postgresql://")) {
            return Optional.empty();
        }

        URI uri = URI.create(texto);
        if (uri.getHost() == null) {
            throw new IllegalStateException("DATABASE_URL sem servidor: verifique o formato postgresql://usuario:senha@servidor/banco");
        }

        String usuario = null;
        String senha = null;
        if (uri.getRawUserInfo() != null) {
            String[] partes = uri.getRawUserInfo().split(":", 2);
            usuario = decodificar(partes[0]);
            senha = partes.length > 1 ? decodificar(partes[1]) : null;
        }

        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
        if (uri.getPort() != -1) {
            jdbc.append(':').append(uri.getPort());
        }
        jdbc.append(uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/postgres" : uri.getRawPath());

        String parametros = parametrosJdbc(uri.getRawQuery());
        if (!parametros.isEmpty()) {
            jdbc.append('?').append(parametros);
        }
        return Optional.of(new Conexao(jdbc.toString(), usuario, senha));
    }

    /** O driver JDBC usa channelBinding em vez de channel_binding (libpq). */
    private static String parametrosJdbc(String consulta) {
        if (consulta == null || consulta.isBlank()) {
            return "";
        }
        return Stream.of(consulta.split("&"))
                .filter(parametro -> !parametro.isBlank())
                .map(parametro -> parametro.startsWith("channel_binding=")
                        ? "channelBinding=" + parametro.substring("channel_binding=".length())
                        : parametro)
                .collect(Collectors.joining("&"));
    }

    private static String decodificar(String valor) {
        return URLDecoder.decode(valor, StandardCharsets.UTF_8);
    }

    /** Depois do carregamento dos arquivos de configuração, para valer sobre eles. */
    @Override
    public int getOrder() {
        return ConfigDataEnvironmentPostProcessor.ORDER + 1;
    }
}
