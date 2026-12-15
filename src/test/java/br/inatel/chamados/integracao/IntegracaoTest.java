package br.inatel.chamados.integracao;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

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
}
