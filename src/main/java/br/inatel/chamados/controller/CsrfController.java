package br.inatel.chamados.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Entrega o token CSRF da sessão para clientes da API (como o Swagger UI).
 * As páginas já recebem o token na meta tag _csrf. Outros sites não conseguem
 * ler esta resposta (mesma origem, sem CORS), então expor o token aqui é seguro.
 */
@RestController
@Tag(name = "Sessão", description = "Token CSRF para requisições de escrita")
public class CsrfController {

    public record CsrfResponse(String headerName, String token) {
    }

    @GetMapping("/api/csrf")
    @Operation(summary = "Token CSRF da sessão atual",
            description = "Envie o valor de token no cabeçalho X-CSRF-TOKEN em POST e PATCH. Válido enquanto a sessão durar.")
    public CsrfResponse csrf(CsrfToken token) {
        return new CsrfResponse(token.getHeaderName(), token.getToken());
    }
}
