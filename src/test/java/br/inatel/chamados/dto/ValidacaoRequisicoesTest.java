package br.inatel.chamados.dto;

import br.inatel.chamados.model.Prioridade;
import br.inatel.chamados.model.StatusChamado;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regras de Bean Validation dos corpos de requisição, sem subir o Spring. */
class ValidacaoRequisicoesTest {

    private static ValidatorFactory fabrica;
    private static Validator validador;

    @BeforeAll
    static void criarValidador() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validador = fabrica.getValidator();
    }

    @AfterAll
    static void fecharValidador() {
        fabrica.close();
    }

    private static Set<String> mensagens(Object corpo) {
        return validador.validate(corpo).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
    }

    private static AbrirChamadoRequest pedido(String titulo, String descricao, Prioridade prioridade) {
        return new AbrirChamadoRequest(titulo, descricao, prioridade, null, null);
    }

    @Test
    void pedidoCompletoEValido() {
        assertTrue(mensagens(pedido("Projetor", "Sem imagem", Prioridade.ALTA)).isEmpty());
    }

    @Test
    void localEEquipamentoSaoOpcionais() {
        var pedido = new AbrirChamadoRequest("Projetor", "Sem imagem", Prioridade.BAIXA,
                new AbrirChamadoRequest.Referencia(1L), null);
        assertTrue(mensagens(pedido).isEmpty());
    }

    @Test
    void camposObrigatoriosAusentes() {
        assertEquals(Set.of("Título é obrigatório", "Descrição é obrigatória", "Prioridade é obrigatória"),
                mensagens(pedido(null, null, null)));
    }

    @Test
    void textosSoComEspacosContamComoVazios() {
        assertEquals(Set.of("Título é obrigatório", "Descrição é obrigatória"),
                mensagens(pedido("   ", "\t", Prioridade.MEDIA)));
    }

    @Test
    void limitesDeTamanhoIguaisAosDoBanco() {
        assertTrue(mensagens(pedido("a".repeat(255), "b".repeat(1000), Prioridade.MEDIA)).isEmpty());
        assertEquals(Set.of("Título deve ter no máximo 255 caracteres", "Descrição deve ter no máximo 1000 caracteres"),
                mensagens(pedido("a".repeat(256), "b".repeat(1001), Prioridade.MEDIA)));
    }

    @Test
    void atribuicaoExigeTecnico() {
        assertEquals(Set.of("Técnico é obrigatório"), mensagens(new AtribuirTecnicoRequest(null)));
        assertTrue(mensagens(new AtribuirTecnicoRequest(3L)).isEmpty());
    }

    @Test
    void mudancaDeStatusExigeStatus() {
        assertEquals(Set.of("Novo status é obrigatório"), mensagens(new AtualizarStatusRequest(null)));
        assertTrue(mensagens(new AtualizarStatusRequest(StatusChamado.EM_ANDAMENTO)).isEmpty());
    }
}
