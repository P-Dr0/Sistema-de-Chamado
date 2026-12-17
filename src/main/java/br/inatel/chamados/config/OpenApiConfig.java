package br.inatel.chamados.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentação OpenAPI da API REST (/api/**). Swagger UI em /swagger-ui.html.
 *
 * <p>A API usa a sessão do login por formulário e proteção CSRF. Para testar
 * escritas no Swagger UI: entrar em /usuarios/login nesta mesma aba do navegador,
 * chamar GET /api/csrf e colar o token em "Authorize" (o cookie de sessão vai sozinho).</p>
 */
@Configuration
public class OpenApiConfig {

    public static final String SESSAO = "sessao";
    public static final String CSRF = "csrf";

    @Bean
    public OpenAPI documentacao() {
        return new OpenAPI()
                .info(new Info()
                        .title("Sistema de Chamados de Manutenção")
                        .version("1.0")
                        .description("""
                                API REST para abrir, acompanhar e atender chamados de manutenção.

                                **Consultas (GET) são públicas.** Escritas exigem login e token CSRF:
                                1. entre em [/usuarios/login](/usuarios/login) nesta aba (o botão "Entrar como visitante" serve para abrir chamados);
                                2. chame `GET /api/csrf` e copie o `token`;
                                3. clique em **Authorize** e cole o token em `csrf`.

                                Erros (400, 403, 404) voltam como texto simples com a mensagem.""")
                        .license(new License().name("Projeto acadêmico (Inatel, C14)")))
                .components(new Components()
                        .addSecuritySchemes(SESSAO, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.COOKIE)
                                .name("JSESSIONID")
                                .description("Cookie de sessão criado pelo login em /usuarios/login (enviado pelo navegador)."))
                        .addSecuritySchemes(CSRF, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("X-CSRF-TOKEN")
                                .description("Token obtido em GET /api/csrf, depois do login.")));
    }
}
