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
 * Regras de acesso da aplicação.
 *
 * <ul>
 *   <li>Público: dashboard, consultas (GET) da API, tela de login e arquivos estáticos.</li>
 *   <li>Qualquer usuário logado: abrir chamado.</li>
 *   <li>TECNICO: listar os chamados atribuídos a ele.</li>
 *   <li>TECNICO e ADMIN: alterar o status (as regras de qual técnico ficam no AtendimentoService).</li>
 *   <li>ADMIN: atribuir técnico e cadastrar locais, equipamentos e usuários.</li>
 * </ul>
 *
 * O login usa a tela própria em /usuarios/login (campos "email" e "senha").
 * Na API, quem não está logado recebe 401 em vez de ser redirecionado para a tela de login.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String[] ROTAS_DA_API = {"/chamados", "/locais", "/equipamentos"};

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(acesso -> acesso
                        .requestMatchers("/usuarios/login", "/css/**", "/js/**", "/favicon.ico", "/error")
                        .permitAll()
                        // Atendimento técnico: precisa vir antes do GET público de /chamados/*
                        .requestMatchers(HttpMethod.GET, "/chamados/atribuidos").hasRole("TECNICO")
                        .requestMatchers(HttpMethod.PATCH, "/chamados/*/tecnico").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/chamados/*/status").hasAnyRole("TECNICO", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/", "/dashboard",
                                "/chamados", "/chamados/*", "/chamados/*/historico", "/locais", "/equipamentos")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/locais", "/equipamentos").hasRole("ADMIN")
                        .requestMatchers("/usuarios", "/usuarios/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(login -> login
                        .loginPage("/usuarios/login")
                        .loginProcessingUrl("/usuarios/login")
                        .usernameParameter("email")
                        .passwordParameter("senha")
                        .defaultSuccessUrl("/dashboard")
                        .failureUrl("/usuarios/login?erro")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/usuarios/logout")
                        .logoutSuccessUrl("/usuarios/login?saiu")
                        .permitAll())
                .exceptionHandling(erros -> erros
                        .defaultAuthenticationEntryPointFor(
                                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                                SecurityConfig::ehRotaDaApi)
                        .defaultAuthenticationEntryPointFor(
                                new LoginUrlAuthenticationEntryPoint("/usuarios/login"),
                                request -> !ehRotaDaApi(request)));
        return http.build();
    }

    private static boolean ehRotaDaApi(HttpServletRequest request) {
        String caminho = request.getRequestURI().substring(request.getContextPath().length());
        for (String rota : ROTAS_DA_API) {
            if (caminho.equals(rota) || caminho.startsWith(rota + "/")) {
                return true;
            }
        }
        return false;
    }
}
