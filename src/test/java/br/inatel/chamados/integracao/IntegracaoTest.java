package br.inatel.chamados.integracao;

import br.inatel.chamados.config.UsuarioAutenticado;
import br.inatel.chamados.model.Usuario;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

/**
 * Base dos testes de integração: sobe a aplicação inteira com o H2 em memória
 * e faz requisições HTTP simuladas pelo MockMvc (passando por filtros,
 * interceptors, conversão de JSON e tratamento de exceções).
 * Cada teste roda em uma transação desfeita ao final, então um não enxerga
 * os dados do outro. As propriedades são as mesmas em todas as classes para
 * que o contexto do Spring seja criado uma única vez.
 */
@SpringBootTest(properties = {
        "app.admin.email=" + IntegracaoTest.ADMIN_EMAIL,
        "app.admin.password=" + IntegracaoTest.ADMIN_SENHA
})
@AutoConfigureMockMvc
@Transactional
abstract class IntegracaoTest {

    static final String ADMIN_EMAIL = "admin@teste.com";
    static final String ADMIN_SENHA = "SenhaAdmin#2026";

    @Autowired
    protected MockMvc mockMvc;

    /** Requisição feita por um usuário logado com perfil SOLICITANTE. */
    protected static RequestPostProcessor comoSolicitante() {
        return user("solicitante@teste.com").roles("SOLICITANTE");
    }

    /** Requisição feita por um usuário logado com perfil TECNICO. */
    protected static RequestPostProcessor comoTecnico() {
        return user("tecnico@teste.com").roles("TECNICO");
    }

    /**
     * Requisição feita por um usuário real do banco, como o Spring Security monta no login.
     * Necessário nos endpoints que usam @AuthenticationPrincipal UsuarioAutenticado.
     */
    protected static RequestPostProcessor logadoComo(Usuario usuario) {
        return user(new UsuarioAutenticado(usuario));
    }

    /** Requisição feita por um usuário logado com perfil ADMIN. */
    protected static RequestPostProcessor comoAdmin() {
        return user(ADMIN_EMAIL).roles("ADMIN");
    }
}
