package br.inatel.chamados.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;

/**
 * Regras de acesso. Projeto de portfólio: ver é público, alterar exige login.
 *
 * <p>Páginas</p>
 * <ul>
 *   <li>Públicas: início, lista e detalhe de chamados, locais e equipamentos.</li>
 *   <li>Logado: novo chamado. TECNICO: meus atendimentos. ADMIN: usuários.</li>
 * </ul>
 *
 * <p>API (/api)</p>
 * <ul>
 *   <li>Consultas (GET) públicas, exceto chamados atribuídos (TECNICO) e técnicos (ADMIN).</li>
 *   <li>Abrir chamado: logado. Status: TECNICO e ADMIN (qual técnico, no AtendimentoService).</li>
 *   <li>Atribuir técnico, cadastrar locais e equipamentos: ADMIN.</li>
 * </ul>
 *
 * Sem login, a API responde 401 e as páginas redirecionam para /usuarios/login.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(acesso -> acesso
                        // arquivos estáticos, login e página de erro
                        .requestMatchers("/usuarios/login", "/css/**", "/js/**", "/img/**", "/favicon.ico", "/robots.txt", "/llms.txt", "/error")
                        .permitAll()

                        // documentação da API (OpenAPI e Swagger UI) e token CSRF
                        .requestMatchers("/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/csrf").permitAll()

                        // API: regras específicas antes das consultas públicas
                        .requestMatchers(HttpMethod.GET, "/api/chamados/atribuidos").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.GET, "/api/tecnicos").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/chamados/*/tecnico").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/chamados/*/status").hasAnyRole("TECNICO", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/locais", "/api/equipamentos").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/chamados").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/chamados", "/api/chamados/*",
                                "/api/chamados/*/historico", "/api/locais", "/api/equipamentos")
                        .permitAll()

                        // páginas: novo chamado antes do detalhe público (/chamados/*)
                        .requestMatchers(HttpMethod.GET, "/chamados/novo").authenticated()
                        .requestMatchers(HttpMethod.GET, "/atendimentos").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.GET, "/", "/dashboard", "/chamados", "/chamados/*",
                                "/locais", "/equipamentos")
                        .permitAll()
                        .requestMatchers("/usuarios", "/usuarios/**").hasRole("ADMIN")

                        .anyRequest().authenticated())
                .formLogin(login -> login
                        .loginPage("/usuarios/login")
                        .loginProcessingUrl("/usuarios/login")
                        .usernameParameter("email")
                        .passwordParameter("senha")
                        .defaultSuccessUrl("/")
                        .failureUrl("/usuarios/login?erro")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/usuarios/logout")
                        .logoutSuccessUrl("/usuarios/login?saiu")
                        .permitAll())
                .exceptionHandling(erros -> erros
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                                SecurityConfig::ehApi)
                        .defaultAuthenticationEntryPointFor(
                                new LoginUrlAuthenticationEntryPoint("/usuarios/login"),
                                request -> !ehApi(request)));
        return http.build();
    }

    private static boolean ehApi(HttpServletRequest request) {
        String caminho = request.getRequestURI().substring(request.getContextPath().length());
        return caminho.startsWith("/api/");
    }
}
