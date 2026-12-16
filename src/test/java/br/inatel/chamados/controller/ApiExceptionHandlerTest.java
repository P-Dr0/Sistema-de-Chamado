package br.inatel.chamados.controller;

import br.inatel.chamados.service.AcessoNegadoException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void deveRetornar400ComAMensagemParaDadosInvalidos() {
        ResponseEntity<String> resposta =
                handler.tratarRequisicaoInvalida(new IllegalArgumentException("Título é obrigatório"));

        assertEquals(HttpStatus.BAD_REQUEST, resposta.getStatusCode());
        assertEquals("Título é obrigatório", resposta.getBody());
    }

    @Test
    void deveRetornar404ComAMensagemQuandoNaoEncontrado() {
        ResponseEntity<String> resposta =
                handler.tratarNaoEncontrado(new NoSuchElementException("Chamado não encontrado com id: 9"));

        assertEquals(HttpStatus.NOT_FOUND, resposta.getStatusCode());
        assertEquals("Chamado não encontrado com id: 9", resposta.getBody());
    }

    @Test
    void deveRetornar403ComAMensagemQuandoAcessoNegado() {
        ResponseEntity<String> resposta =
                handler.tratarAcessoNegado(new AcessoNegadoException("Este chamado está atribuído a outro técnico."));

        assertEquals(HttpStatus.FORBIDDEN, resposta.getStatusCode());
        assertEquals("Este chamado está atribuído a outro técnico.", resposta.getBody());
    }
}
